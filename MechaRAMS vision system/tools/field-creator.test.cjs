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
 await click('addArea');
 const controls=page.locator('#areas tr').last().locator('input');
 for(const [i,v] of ['Crossbar','3.95','1.9','4.1','2.1'].entries())
   await controls.nth(i).fill(v);
 await page.locator('#margin').fill('0.9');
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
 const custom=await download('areaSave');
 assert.equal(JSON.parse(custom).fieldSha256,sha(generated));
 await open('fieldFile',{name:'layout.json',mimeType:'application/json',buffer:generated});
 await waitText('source','locked layout');
 await open('areaFile',{name:'map.json',mimeType:'application/json',buffer:custom});
 await waitText('msg','1 restricted');
 assert.deepEqual(await download('areaSave'),custom);
 assert.deepEqual(errors,[]);
 console.log('PASS local HTML uploads, two downloads, byte pairing, named areas, bad coordinates, removal, stale files, round trip');
 } finally {await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
