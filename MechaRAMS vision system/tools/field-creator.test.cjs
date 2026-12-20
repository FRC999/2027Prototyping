// Offline Chromium regression. Run with Node.js and Playwright installed.
// Optional first argument saves the new simulation-only negative fixture without overwriting a file.
const {chromium}=require('playwright');
const {resolve}=require('node:path');
const {pathToFileURL}=require('node:url');
const fs=require('node:fs'),assert=require('node:assert/strict'),{createHash}=require('node:crypto');
const root=resolve(__dirname,'../..'),fieldDir=resolve(root,'VisionTestingAndCalibration/src/main/deploy/apriltags');
const field=resolve(fieldDir,'practice-field.json'),areas=resolve(fieldDir,'practice-areas.json');
const sha=b=>createHash('sha256').update(b).digest('hex');
(async()=>{
 const browser=await chromium.launch({headless:true});
 try {
 const page=await browser.newPage({viewport:{width:1150,height:1300}});
 page.setDefaultTimeout(4000);
 const errors=[];
 page.on('pageerror',e=>errors.push(e.message));
 page.on('dialog',d=>d.accept());
 await page.goto(pathToFileURL(resolve(root,'MechaRAMS vision system/tools/field-creator.html')).href);
 const click=id=>page.locator('#'+id).click();
 const waitText=async(id,s)=>page.locator('#'+id).filter({hasText:s}).waitFor();
 const open=async (id,file)=>{await page.locator('#'+id).setInputFiles(file)};
 const download=async id=>{
   const [file]=await Promise.all([page.waitForEvent('download'),click(id)]);
   return fs.readFileSync(await file.path());
 };
 await open('fieldFile',field);
 await waitText('source','locked layout');
 assert(await page.locator('#areaSave').isDisabled());
 assert.deepEqual(await download('save'),fs.readFileSync(field));
 await open('areaFile',areas);
 await waitText('msg','1 restricted');
 assert.deepEqual(await download('areaSave'),fs.readFileSync(areas));
 await waitText('summary','11 clear / 0 blocked');
 const fixture=JSON.parse(fs.readFileSync(resolve(root,'VisionTestingAndCalibration/src/test/resources/preview.json')));
 const routes=await page.evaluate(f=>evaluateRoutes(f.course,8,4,f.areas),fixture);
 assert.deepEqual(routes.map(r=>r.name),Object.keys(fixture.expected));
 for(const r of routes){
   const targets=r.legs.map(({to:p})=>[p.x,p.y,p.heading].map(n=>+n.toFixed(9)));
   assert.deepEqual(targets,fixture.expected[r.name]);
   assert.equal(r.blocker,fixture.blocked[r.name]||'');
 }
 const upload=data=>open('areaFile',{name:'plan.json',mimeType:'application/json',buffer:Buffer.from(JSON.stringify(data))});
 const {course,...legacy}=JSON.parse(fs.readFileSync(areas));
 await upload({...legacy,version:1});
 await waitText('report','Imported v1');
 assert(await page.locator('#areaSave').isDisabled());
 assert.equal(await page.locator('#routes tr').count(),0);
 await click('demo');
 await waitText('summary','11 clear');
 await click('addArea');
 const controls=page.locator('#areas tr').last().locator('input');
 for(const [i,v] of ['Crossbar','3.95','1.9','4.1','2.1'].entries())
   await controls.nth(i).fill(v);
 await waitText('summary','5 clear / 6 blocked');
 const route=name=>page.getByRole('button',{name,exact:true});
 const row=name=>page.locator('#routes tr').filter({has:route(name)});
 assert.match(await row('FORWARD').innerText(),/Leg 1 \/ Crossbar/);
 assert.match(await row('REVERSE').innerText(),/Clear/);
 await route('SQUARE_LEFT').click();
 await click('zoom');
 await waitText('detail','4. 2.500, 2.000');
 await click('all');
 for(const [key,value] of Object.entries({heading:181,x:-1,y:5,step:0,turn:180,clearance:-1,corridor:0})){
   await page.fill('#'+key,String(value));
   assert.equal(await page.locator('#routes tr').count(),0);
   assert(await page.locator('#areaSave').isDisabled());
   await page.fill('#'+key,String(course[key]));
 }
 await page.fill('#x','0.9');
 await waitText('summary','11 blocked');
 assert.match(await row('CW').innerText(),/Field boundary/);
 await page.fill('#x','3.1');
 assert.match(await row('CCW').innerText(),/Crossbar/);
 await page.fill('#x','2.5');
 await page.fill('#heading','90');
 assert.match(await row('FORWARD').innerText(),/2.500, 2.600/);
 assert.match(await row('RIGHT').innerText(),/Crossbar/);
 const rotated=await download('areaSave');
 assert.equal(JSON.parse(rotated).course.heading,90);
 await click('demo');
 await upload(JSON.parse(rotated));
 await page.waitForFunction(()=>document.getElementById('heading').value==='90');
 await upload({...legacy,course:{...course,heading:'90'}});
 await waitText('report','not loaded');
 await click('demo');
 await waitText('msg','2 restricted');

 const data=await download('areaSave');
 assert.equal(JSON.parse(data).fieldSha256,sha(fs.readFileSync(field)));
 assert.equal(JSON.parse(data).areas[1].xMin,3.95);
 await waitText('hash',sha(data));
 if(process.argv[2])fs.writeFileSync(process.argv[2],data,{flag:'wx'});
 for(const [i,bad,good] of [[0,'Demo tag board','Crossbar'],[1,'-1','3.95'],[2,'','1.9'],[3,'3.8','4.1'],[4,'8','2.1']]){
   await controls.nth(i).fill(bad);assert(await page.locator('#areaSave').isDisabled());
   await controls.nth(i).fill(good);assert(await page.locator('#areaSave').isEnabled());
 }
 await page.locator('#areas tr').last().locator('button').click();
 assert.equal(await page.locator('#areas tr').count(),1);
 await click('example');
 await open('areaFile',areas);await waitText('report','not loaded');
 assert.equal(await page.locator('#areas tr').count(),0);
 const generated=await download('save');assert.deepEqual(Object.keys(JSON.parse(generated)),['field','tags']);
 await click('addArea');
 for(const [i,v] of ['East wall','7.5','0','8','4'].entries())await controls.nth(i).fill(v);
 await click('demo');
 const custom=await download('areaSave');
 assert.equal(JSON.parse(custom).fieldSha256,sha(generated));
 await open('fieldFile',{name:'layout.json',mimeType:'application/json',buffer:generated});
 await waitText('source','locked layout');
 await open('areaFile',{name:'map.json',mimeType:'application/json',buffer:custom});
 await waitText('msg','1 restricted');
 assert.deepEqual(await download('areaSave'),custom);
 if(process.env.CAPTURE_PREVIEW){
   await open('fieldFile',field);await waitText('msg','Add at least');
   await upload(JSON.parse(data));await waitText('summary','6 blocked');
   await click('zoom');
   await page.locator('#preview').screenshot({path:process.env.CAPTURE_PREVIEW});
 }
 assert.deepEqual(errors,[]);
 console.log('PASS all route targets, blockers, rotation, v1 upgrade, v2 validation, local HTML uploads, two downloads, byte pairing, named areas, bad coordinates, removal, stale files, round trip');
 } finally {await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
