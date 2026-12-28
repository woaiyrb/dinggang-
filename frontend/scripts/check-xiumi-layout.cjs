// Playwright CLI browser regression. Run after opening an isolated student editor
// with all API calls intercepted. Never run against a real unsaved user draft.
async page => {
 const check=(ok,message)=>{if(!ok)throw new Error(message)};
 const settlePreview=async(title,body)=>{
   for(let i=0;i<40;i++) {
     const host=await page.locator(`iframe[title="${title}"]`).evaluate(el=>el.clientWidth);
     const ready=await body.evaluate((el,width)=>!!el.querySelector('#fixture-end') && el.getBoundingClientRect().width<=width+1,host).catch(()=>false);
     if(ready)return;
     await page.waitForTimeout(50);
   }
   throw new Error(`${title}: canvas did not fit measured host width`);
 };
 // Keep fixture images local; uploading attachments is outside this layout test.
 await page.evaluate(() => window.tinymce.activeEditor.options.set('automatic_uploads', false));
 const image='data:image/svg+xml,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="960" height="240"><rect width="960" height="240" fill="#315b7a"/></svg>');
 const html=`<section id="fixture" style="width:960px;font-size:16px;line-height:24px;background:#edf3f8"><p id="fixture-start">复测首段</p><section style="display:flex;width:960px"><section style="width:480px;flex-shrink:0;background:#dbeafe;height:100px">左栏</section><section id="fixture-right" style="width:480px;flex-shrink:0;background:#fde68a;height:100px">右栏</section></section><img src="${image}" width="960" height="240" alt="测试图片">${Array.from({length:24},(_,i)=>`<p>复测段落${i+1}</p>`).join('')}<p id="fixture-end">复测末段</p></section>`;
 const measure=root=>{
   const doc=root.ownerDocument,win=doc.defaultView;
   const start=root.querySelector('#fixture-start'),right=root.querySelector('#fixture-right'),box=root.querySelector('#fixture'),img=root.querySelector('img');
   return {viewport:doc.documentElement.clientWidth,scroll:doc.documentElement.scrollWidth,margin:win.getComputedStyle(start).marginTop,lineHeight:win.getComputedStyle(start).lineHeight,paragraphs:box.querySelectorAll('p').length,right:right.getBoundingClientRect().right,imageWidth:img.getBoundingClientRect().width,imageHeight:img.getBoundingClientRect().height};
 };
 const assertLayout=(m,label)=>{
   check(m.scroll<=m.viewport+1,`${label}: horizontal overflow ${JSON.stringify(m)}`);
   check(m.right<=m.viewport+1,`${label}: right column clipped`);
   check(m.paragraphs===26,`${label}: missing content`);
   check(m.margin==='10px' && m.lineHeight==='24px',`${label}: typography changed`);
   check(Math.abs(m.imageWidth/m.imageHeight-4)<0.1,`${label}: image distorted`);
 };
 await page.getByRole('button',{name:'导入',exact:true}).click();
 await page.getByRole('textbox',{name:'粘贴从秀米复制的排版内容',exact:true}).fill(html);
 const importBody=page.frameLocator('iframe[title="秀米导入预览"]').locator('body');
 await importBody.locator('#fixture-end').waitFor();
 await settlePreview('秀米导入预览',importBody);
 const imported=await importBody.evaluate(measure); assertLayout(imported,'import');
 await page.screenshot({path:'output/playwright/xiumi-fixed-import.png'});
 await page.getByRole('button',{name:'导入到正文',exact:true}).click();
 const editor=page.frameLocator('iframe.tox-edit-area__iframe').locator('body');
 await editor.locator('#fixture-end').waitFor();
 const edited=await editor.evaluate(measure); assertLayout(edited,'editor');
 await page.getByPlaceholder('请输入稿件标题').fill('排版回归测试');
 await page.getByRole('button',{name:'预览',exact:true}).last().click();
 const preview=page.frameLocator('iframe[title="当前稿件预览"]').locator('body');
 await preview.locator('#fixture-end').waitFor();
 await settlePreview('当前稿件预览',preview);
 const previewed=await preview.evaluate(measure); assertLayout(previewed,'preview');
 await page.screenshot({path:'output/playwright/xiumi-fixed-preview.png'});
 await page.getByRole('button',{name:'返回编辑',exact:true}).click();
 // Exercise TinyMCE's clipboard pipeline rather than just setContent.
 await page.evaluate(html=>{
   const editor=window.tinymce.activeEditor;
   editor.setContent(''); editor.execCommand('mceInsertClipboardContent',false,{html});
 },html);
 const pasted=await editor.evaluate(measure); assertLayout(pasted,'paste');
 await page.setViewportSize({width:390,height:844});
 const mobileEditor=await editor.evaluate(measure); assertLayout(mobileEditor,'mobile editor');
 await page.getByRole('button',{name:'导入',exact:true}).click();
 await page.getByRole('textbox',{name:'粘贴从秀米复制的排版内容',exact:true}).fill(html);
 await importBody.locator('#fixture-end').waitFor();
 await settlePreview('秀米导入预览',importBody);
 const mobileImport=await importBody.evaluate(measure); assertLayout(mobileImport,'mobile import');
 const dialog=page.getByRole('dialog',{name:'导入秀米排版',exact:true});
 check(await dialog.evaluate(el=>el.scrollWidth<=el.clientWidth+1),'mobile import dialog overflow');
 await page.getByRole('button',{name:'取消',exact:true}).click();
 await page.getByRole('button',{name:'预览',exact:true}).last().click();
 await preview.locator('#fixture-end').waitFor();
 await settlePreview('当前稿件预览',preview);
 const mobilePreview=await preview.evaluate(measure); assertLayout(mobilePreview,'mobile preview');
 await page.screenshot({path:'output/playwright/xiumi-fixed-mobile.png'});
 return {imported,edited,previewed,pasted,mobileEditor,mobileImport,mobilePreview,realWrites:0};
}
