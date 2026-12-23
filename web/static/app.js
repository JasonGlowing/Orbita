const form = document.querySelector('form')
const fields = document.querySelector('#fields')
const title = document.querySelector('h1')
const subtitle = document.querySelector('#subtitle')
const submit = document.querySelector('.primary')
const change = document.querySelector('#switch')
const notice = document.querySelector('#notice')
const registerFields = [
  ['name','Имя','Александр','text','given-name'],
  ['login','Логин','alex_21','text','username'],
  ['email','Электронная почта','alex@example.ru','email','email'],
  ['phone','Телефон','+7 (900) 123-45-67','tel','tel'],
  ['password','Пароль','Минимум 8 символов','password','new-password'],
  ['repeat','Повторите пароль','Введите пароль ещё раз','password','new-password']
]
const loginFields = [
  ['account','Логин или почта','alex_21','text','username'],
  ['password','Пароль','Введите пароль','password','current-password']
]
let mode = 'register'
const eye = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><path d="M2 12Q12 -3 22 12Q12 27 2 12Z"/><circle cx="12" cy="12" r="3"/>'
function makeField([id,label,hint,type,autocomplete]) {
  const block = document.createElement('div')
  const secret = type === 'password'
  if(secret || mode==='login') block.className='wide'
  block.innerHTML = '<label></label><div class="control"><input required></div><small aria-live="polite"></small>'
  const field = block.querySelector('input')
  Object.assign(field,{id,type,autocomplete,placeholder:hint,maxLength:254})
  block.querySelector('label').htmlFor=id
  block.querySelector('label').textContent=label
  block.querySelector('small').id=id+'Error'
  field.setAttribute('aria-describedby',id+'Error')
  if(secret){
    field.className='secret'
    const toggle=document.createElement('button')
    toggle.type='button'
    toggle.className='eye'
    function updateEye(){
      const hidden=field.type==='password'
      toggle.setAttribute('aria-label',hidden?'Показать пароль':'Скрыть пароль')
      toggle.innerHTML=eye+(hidden?'':'<path d="M3 3L21 21"/>')+'</svg>'
    }
    updateEye()
    toggle.onclick=()=>{
      field.type=field.type==='password'?'text':'password'
      updateEye()
    }
    field.after(toggle)
  }
  if(id==='password' && mode==='register'){
    block.insertAdjacentHTML('beforeend','<div class="meter"><i></i><i></i><i></i><i></i><span aria-live="polite">Надёжность пароля</span></div>')
  }
  field.onblur=()=>{ if(field.getAttribute('aria-invalid')!=='true') validate(field) }
  field.oninput=()=>{
    notice.textContent=''
    if(field.hasAttribute('aria-invalid')) validate(field)
    if(id==='password' && mode==='register'){
      strength(field.value)
      const repeat=document.getElementById('repeat')
      if(repeat.value) validate(repeat)
    }
  }
  fields.append(block)
}
function strength(value){
  const kinds=[/\d/,/[а-яёa-z]/,/[А-ЯЁA-Z]/,/[^a-zа-яё0-9]/i].filter(re=>re.test(value)).length
  let score=value.length<8 || new Set(value).size<4 ? 1 : Math.min(4,kinds+Number(value.length>=12))
  if(!value) score=0
  document.querySelectorAll('.meter i').forEach((bar,i)=>{
    bar.style.background=i<score?['','#d93857','#eb9628','#5381ef','#159c77'][score]:''
  })
  document.querySelector('.meter span').textContent=['Надёжность пароля','Слабый','Средний','Хороший','Надёжный'][score]
}
function error(field,message){
  document.getElementById(field.id+'Error').textContent=message
  field.setAttribute('aria-invalid',String(!!message))
  return !message
}
function validate(field){
  const value=field.value.trim()
  if(!value) return error(field,'Заполните поле')
  let message=''
  if(mode==='register'){
    switch(field.id){
      case 'name':
        if(!/^\p{L}+(?:[ '\u2019-]\p{L}+)*$/u.test(value)) message='Введите имя буквами'
        break
      case 'login':
        if(!/^[a-zA-Z0-9_]{3,24}$/.test(value)) message='От 3 до 24 символов — латиница, цифры или _'
        break
      case 'email':
        if(field.validity.typeMismatch || !/^[^@\s.]+(?:\.[^@\s.]+)*@[^@\s]+\.[a-z]{2,}$/i.test(value)) message='Пример адреса — name@mail.ru'
        break
      case 'phone':
        if(!/^(?:\+7|7|8)(?:\(\d{3}\)|\d{3})\d{7}$/.test(value.replace(/[\s-]/g,''))) message='Введите 11 цифр с +7 или 8'
        break
      case 'password':
        if(field.value.length<8) message='Нужно минимум 8 символов'
        break
      case 'repeat':
        if(field.value!==document.getElementById('password').value) message='Пароли не совпадают'
    }
  }
  return error(field,message)
}
function render(next,greeting=''){
  mode=next
  const registering=mode==='register'
  form.hidden=mode==='done'
  fields.replaceChildren()
  notice.textContent=''
  if(form.hidden){
    title.textContent=greeting
    subtitle.textContent='Вы вошли в аккаунт на этом устройстве.'
    change.previousElementSibling.textContent=''
    change.textContent='Выйти'
  }else{
    title.textContent=registering?'Создать аккаунт':'Войти в аккаунт'
    subtitle.textContent=registering?'Введите свои данные для регистрации':'Введите логин или почту и пароль'
    submit.textContent=registering?'Зарегистрироваться':'Войти'
    change.previousElementSibling.textContent=registering?'Уже есть аккаунт?':'Нет аккаунта?'
    change.textContent=registering?'Войти':'Зарегистрироваться'
    ;(registering?registerFields:loginFields).forEach(makeField)
  }
  document.title='Орбита · '+title.textContent
}
change.onclick=()=>{
  render(mode==='login'?'register':'login')
  title.focus()
}
form.onsubmit=async event=>{
  event.preventDefault()
  if(submit.disabled)return
  const inputs=Array.from(fields.querySelectorAll('input'))
  const invalid=inputs.filter(field=>!validate(field))
  if(invalid.length){invalid[0].focus();return}
  const data = Object.fromEntries(inputs.map(input => [
    input.id === 'account' ? 'login' : input.id,
    input.type === 'password' || ['password','repeat'].includes(input.id) ? input.value : input.value.trim()
  ]))
  submit.disabled = change.disabled = true
  inputs.forEach(input => input.readOnly = true)
  try {
    const response = await fetch('/' + mode, {
      method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(data)
    })
    if (!response.ok) throw new Error()
    const {name,errors} = await response.json()
    if (name) {
      render('done',mode === 'register' ? 'Регистрация прошла успешно!' : 'Здравствуйте, ' + name + '!')
      title.focus()
    } else {
      let first
      for (const [key,message] of Object.entries(errors)) {
        const input = inputs.find(i => i.id === key)
        if (input) { error(input,message); first ??= input }
        else notice.textContent = message
      }
      first?.focus()
    }
  } catch {
    notice.textContent = 'Не удалось сохранить или проверить данные. Проверьте запуск сервера Python.'
  } finally {
    submit.disabled = change.disabled = false
    inputs.forEach(input => input.readOnly = false)
  }
}
render('register')
