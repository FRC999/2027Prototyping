"""Synthetic rigs only. No dimensions below are measured camera constants."""
import json
from pathlib import Path
import unittest

import cv2
import numpy as np
from scipy.spatial.transform import Rotation
import solve

TRUTH = np.array([[-.273, .288, .402, 1., -16.5, 163.],
                  [-.286, -.289, .414, -1., -19., -162.6],
                  [.011, .341, .391, .5, -17.8, 108.4],
                  [.003, -.339, .385, -.5, -18.7, -109.]])
SURVEY = Path(__file__).resolve().parents[2] / "src/main/deploy/apriltags/practice-field.json"


def synthetic(noise=0.0):
    tags = {}
    for t in json.loads(SURVEY.read_text())["tags"]:
        xyz, q = t["pose"]["translation"], t["pose"]["rotation"]["quaternion"]
        tags[str(t["ID"])] = [xyz[k] for k in "xyz"] + [0,0,2*np.arctan2(q["Z"],q["W"])]
    field = dict(tags=tags, frameLength=.6985, frameWidth=.6985, tagSize=.1651,
                 xy=[[-.2825,.2835],[-.2825,-.2835],[0,.34925],[0,-.34925]],
                 pitch=-18, yaw=[162,-162,108,-108])
    k = np.array([[720.,0,640],[0,721.,400],[0,0,1.]])
    d = np.array([-.08,.04,.0003,-.0007,.01,0,0,0])
    rng = np.random.default_rng(12)
    doc = dict(session="fixture",schema=1,captures=[],excluded=[],
               heights=[[round(p[2]*1000)+2,3] for p in TRUTH])
    for heading in [0,90,-90,180]:
        body = Rotation.from_euler("z",heading,degrees=True).as_matrix()
        for xy in [[3,2],[4,2.5],[5,3.5],[3.5,3]]:
            robot = np.array([*xy,0.])
            x,y,_ = robot+body @ [-.34925,-.34925,0]
            req = dict(id=str(len(doc["captures"])),x=x,y=y,heading=heading,corner="RR")
            cameras = []
            for idx,p in enumerate(TRUTH):
                mount = Rotation.from_euler("xyz",p[3:],degrees=True).as_matrix()
                obs = []
                for key, pose in tags.items():
                    orientation = Rotation.from_euler("z",pose[-1]).as_matrix()
                    if (robot-pose[:3]) @ orientation[:,0] <= 0:
                        continue
                    world = np.array([[0,-1,-1],[0,1,-1],[0,1,1],[0,-1,1]])*.08255 @ orientation.T+pose[:3]
                    forward,left,up = (((world-robot) @ body-p[:3]) @ mount).T
                    if min(forward)<.5:
                        continue
                    points = np.column_stack([-left,-up,forward])
                    pixels = cv2.projectPoints(points,np.zeros(3),np.zeros(3),k,d)[0].reshape(4,2)
                    if np.any(pixels<0) or np.any(pixels>[1280,800]):
                        continue
                    pixels += rng.normal(0,noise,pixels.shape)
                    obs.append(dict(id=int(key),uv=pixels.flatten().tolist()))
                cameras.append(dict(name="demo-"+str(idx),K=k.flatten().tolist(),D=d.tolist(),
                                    frames=[dict(tags=obs)] if obs else []))
            doc["captures"].append(dict(request=req,field=field,cameras=cameras))
    return doc


class SolverTest(unittest.TestCase):
    def test_all_four_and_independent_height(self):
        doc=synthetic()
        result=solve.solve(doc,0)
        json.dumps(result,allow_nan=False)
        for r,p in zip(result["cameras"],TRUTH):
            self.assertNotIn("error",r)
            for key in ["free","bearing"]:
                np.testing.assert_allclose(r[key],p*[1000,1000,1000,1,1,1],atol=.001)
            self.assertAlmostEqual(r["heightDifferenceMm"],-2.,places=4)
            self.assertLess(abs(r["assisted"][2]-(p[2]*1000+2)),2.)
            self.assertLess(max(row["xyErrorMm"] for row in r["validation"]),.01)

    def test_noisy_holdouts_and_exclusions(self):
        doc=synthetic(.2)
        doc["excluded"]=["2"]
        doc["noise"]={"cornerMm":1,"headingDeg":.05,"tagMm":1}
        r=solve.solve_camera(doc,0,20)
        self.assertEqual(len(r["interval95"]),2)
        self.assertEqual(len(r["covariance"]),6)
        self.assertGreater(len(r["omissions"]),1)
        self.assertLess(abs(r["free"][-1]-163),.3)
        self.assertLess(np.median([v["xyErrorMm"] for v in r["validation"]]),25)

    def test_separate_validation_excludes_repeats(self):
        import copy
        doc = synthetic()
        reserved = next(c for c in doc["captures"] if c["cameras"][0]["frames"])
        doc["captures"].append(copy.deepcopy(reserved))
        reserved["request"]["validation"] = True
        for tag in reserved["cameras"][0]["frames"][0]["tags"]:
            tag["uv"] = [v+4 for v in tag["uv"]]
        r = solve.solve_camera(doc, 0, 0)
        np.testing.assert_allclose(r["free"], TRUTH[0]*[1000,1000,1000,1,1,1], atol=.001)
        self.assertEqual(len(r["heldOut"]), 1)
        self.assertGreater(r["heldOut"][0]["errorPx"], 1)

    def test_incomplete_camera_independent(self):
        doc=synthetic()
        for cap in doc["captures"]:
            cap["cameras"][0]["K"]=[]
            cap["cameras"][1]["frames"]=[]
        results=solve.solve(doc,0)["cameras"]
        self.assertIn("intrinsics",results[0]["error"])
        self.assertIn("error",results[1])
        self.assertIn("free",results[2])

    def test_cardinal_geometry(self):
        for corner in ["FL","FR","RL","RR"]:
            for heading in [0,90,-90,180]:
                a=.34925 if corner[0]=="F" else -.34925
                b=.34925 if corner[1]=="L" else -.34925
                x,y={0:(a,b),90:(-b,a),-90:(b,-a),180:(-a,-b)}[heading]
                req=dict(x=x+3.1,y=y+2.3,heading=heading,corner=corner)
                xyz,_=solve.center(req,{"frameLength":.6985,"frameWidth":.6985})
                np.testing.assert_allclose(xyz,[3.1,2.3,0])


if __name__=="__main__":
    unittest.main()
