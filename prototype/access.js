for (const button of document.querySelectorAll('[data-mode]')) {
  button.onclick = () => {
    const register = button.dataset.mode === 'register';
    document.querySelector('#login').hidden = register;
    document.querySelector('#register').hidden = !register;
    document.querySelector('#accessTitle').textContent = register ? '创建校园账号' : '欢迎回来';
    document.querySelector('#accessIntro').textContent = register ? '用手机号注册，填写你的校园身份信息。' : '登录后查看你的收藏、消息与订单。';
    document.querySelectorAll('[data-mode]').forEach(b => b.setAttribute('aria-pressed', String(b === button)));
  };
}
const registration = document.querySelector('#register');
let demoCode = '';
document.querySelector('#sms').onclick = () => {
  if (!registration.elements.phone.reportValidity()) return;
  demoCode = String(Math.floor(100000 + Math.random()*900000));
  registration.elements.code.value = demoCode;
  toast('演示验证码已填入');
};
for (const form of document.querySelectorAll('.access-form form')) form.onsubmit = e => {
  e.preventDefault();
  if (form === registration && (!demoCode || form.elements.code.value !== demoCode)) {
    toast('请获取并填写演示验证码');
    return;
  }
  toast(form === registration ? '注册成功（演示）' : '登录成功（演示）');
  setTimeout(() => location.href = 'index.html', 550);
};
