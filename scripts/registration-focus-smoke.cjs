const { chromium } = require('../target/browser-tools/node_modules/playwright');
const assert = require('node:assert/strict');
const base = process.env.REGISTRATION_TEST_URL || 'http://localhost:19006';
const fields = [
 ['name', 'William de teste'], ['email', 'teste@example.invalid'],
 ['phoneString', '11912345678'], ['city', 'São Paulo'],
 ['password', 'SenhaSegura2026!'], ['confirmPassword', 'SenhaSegura2026!'],
];
(async () => {
 const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless: true });
 try {
  for (const mobile of [true, false]) {
   const context = await browser.newContext({ viewport: mobile ? {width:390,height:844} : {width:1280,height:900}, isMobile: mobile, hasTouch: mobile });
   const page = await context.newPage(); const errors=[]; page.on('pageerror', e=>errors.push(e.message));
   await page.goto(base + '/register');
   await page.locator('#register-name').waitFor();
   await page.evaluate(() => { window.__registrationInputs = Array.from(document.querySelectorAll('input')); });
   const stable = () => page.evaluate(() => window.__registrationInputs.every(node => node.isConnected && document.getElementById(node.id) === node));
   for (const [id, value] of fields) {
    const input = page.locator('#register-' + id); await input.click();
    await input.pressSequentially(value, {delay:20});
    assert.equal(await input.inputValue(), value, id + ': preserves typed text');
    assert.equal(await input.evaluate(el => document.activeElement === el), true, id + ': retains focus while typing');
    assert.equal(await stable(), true, id + ': inputs stay mounted');
    assert.equal(await input.getAttribute('autocomplete'), 'off');
   }
   const name=page.locator('#register-name'); await name.click();
   await name.evaluate(el => el.setSelectionRange(3,3)); await page.keyboard.type('X');
   assert.equal(await name.inputValue(), 'WilXliam de teste');
   assert.equal(await name.evaluate(el => el.selectionStart), 4);
   assert.equal(await name.evaluate(el => document.activeElement===el), true);
   for(let i=0;i<fields.length-1;i++) {
    const current=page.locator('#register-'+fields[i][0]); await current.focus(); await current.press('Enter');
    assert.equal(await page.locator('#register-'+fields[i+1][0]).evaluate(el=>document.activeElement===el), true, 'Next advances only on submit');
   }
   const password=page.locator('#register-password'); await password.focus();
   if(mobile) { await page.setViewportSize({width:390,height:420}); await password.pressSequentially('x'); await password.press('Backspace'); assert.equal(await password.evaluate(el=>document.activeElement===el), true); await page.setViewportSize({width:390,height:844}); }
   for (const id of ['name','password','email','confirmPassword','city','phoneString']) { const input=page.locator('#register-'+id); await input.click(); await input.pressSequentially('x'); await input.press('Backspace'); assert.equal(await input.evaluate(el=>document.activeElement===el),true); }
   assert.equal(await stable(),true);
   await page.getByText('Cadastrar',{exact:true}).filter({visible:true}).click();
   await page.getByText('Aceite os Termos de Uso e a Política de Privacidade.',{exact:true}).waitFor();
   assert.equal(await stable(),true,'validation preserves all input instances'); assert.deepEqual(errors,[]);
   console.log(JSON.stringify({mode:mobile?'mobile browser':'desktop browser',status:'passed',checks:['typing focus','input identity','caret edit in middle','explicit next navigation','secure/non-secure field transitions','viewport resize','validation']}));
   await context.close();
  }
 } finally { await browser.close(); }
})().catch(e=>{console.error(e);process.exitCode=1;});
