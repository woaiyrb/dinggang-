// Run in a disposable Playwright CLI session opened at http://127.0.0.1:3000:
// playwright-cli -s=student-dialog-check run-code --filename scripts/check-student-dialog.cjs
// Every API request is intercepted; no production credentials or writes are used.
async page => {
  const origin = 'http://127.0.0.1:3000';
  const teacher = { id: 900001, username: 'isolated_teacher', nickname: '隔离教师', role_code: 'TEACHER', team_id: 900001 };
  const student = { id: 900002, username: 'isolated_student', nickname: '隔离学生', role_code: 'STUDENT', team_id: 900001, team_name: '隔离分队', status: 1, phone: '' };
  const writes = [];
  let rejectSave = true;
  const check = (condition, message) => { if (!condition) throw new Error(message); };
  await page.goto(`${origin}/login`);
  await page.unrouteAll();
  await page.route(`${origin}/api/**`, async route => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    let data = { items: [], total: 0, unread_count: 0 };
    if (request.method() !== 'GET') {
      check(path.endsWith('/teacher/students/900002/update'), `Unexpected write: ${path}`);
      writes.push(request.postDataJSON());
      if (rejectSave) return route.fulfill({status: 403, json: {code: 403, message: '隔离测试：当前无编辑权限'}});
      Object.assign(student, request.postDataJSON());
    } else if (path.endsWith('/teacher/teams')) data = [{ id: 900001, team_name: '隔离分队', status: 1 }];
    else if (path.endsWith('/teacher/students')) data = { items: [student], total: 1, page_no: 1, page_size: 10 };
    else if (path.endsWith('/teacher/students/900002')) data = student;
    await route.fulfill({json: {code: 200, data, message: 'isolated test'}});
  });
  try {
    await page.evaluate(user => {
      sessionStorage.setItem('access_token', 'isolated-ui-test');
      sessionStorage.setItem('user_info', JSON.stringify(user));
    }, teacher);
    await page.goto(`${origin}/web/students`);
    await page.getByRole('button', {name: '编辑', exact: true}).click();
    const name = page.getByRole('textbox', {name: '学生姓名 必填', exact: true});
    const phone = page.getByRole('textbox', {name: '手机号', exact: true});
    await name.click();
    check(await name.evaluate(el => el === document.activeElement), 'Mouse click must focus name');
    await page.keyboard.press('ControlOrMeta+A');
    await page.keyboard.type('更新学生');
    check(await name.inputValue() === '更新学生', 'Typing must update name');
    await page.keyboard.press('Tab');
    check(await phone.evaluate(el => el === document.activeElement), 'Tab must focus phone');
    await page.keyboard.press('Shift+Tab');
    check(await name.evaluate(el => el === document.activeElement), 'Shift+Tab must return to name');
    await phone.click();
    check(await phone.evaluate(el => el === document.activeElement), 'Mouse click must focus phone');
    await page.keyboard.type('13800000000');
    await page.getByRole('button', {name: '保存账号', exact: true}).click();
    await page.locator('.error-text').filter({hasText: '当前无编辑权限'}).waitFor();
    check(await name.inputValue() === '更新学生', 'Failed save must preserve form');
    rejectSave = false;
    await page.getByRole('button', {name: '保存账号', exact: true}).click();
    await page.getByRole('dialog').waitFor({state: 'hidden'});
    await page.getByRole('rowheader', {name: '更新学生 isolated_student'}).waitFor();
    check(writes.length === 2 && writes[1].nickname === '更新学生' && writes[1].phone === '13800000000', 'Update payload and retry');
    await page.getByRole('button', {name: '新增学生账号', exact: true}).click();
    const account = page.getByPlaceholder('建议填写学号，账号不可重复');
    await account.click();
    await page.keyboard.type('new_isolated_student');
    check(await account.inputValue() === 'new_isolated_student', 'Create form must accept mouse and keyboard input');
    await page.keyboard.press('Tab');
    check(await page.getByPlaceholder('至少 6 个字符', {exact: true}).evaluate(el => el === document.activeElement), 'Create Tab must reach password');
    await page.keyboard.press('Escape');
    await page.getByRole('dialog').waitFor({state: 'hidden'});
    await page.getByRole('button', {name: '新增学生账号', exact: true}).click();
    await page.mouse.click(5, 5);
    await page.getByRole('dialog').waitFor({state: 'hidden'});
    return {passed: ['mouse focus and typing', 'Tab and Shift+Tab', 'failed save retains input', 'successful edit refreshes list', 'create input', 'Escape and overlay dismiss'], simulatedWrites: writes.length, realWrites: 0};
  } finally {
    await page.evaluate(() => sessionStorage.clear());
    await page.goto(`${origin}/login`);
    await page.unrouteAll();
  }
}
