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
function database(){
  return new Promise((resolve,reject)=>{
    const request=indexedDB.open('orbita',1)
    request.onupgradeneeded=()=>{
      const users=request.result.createObjectStore('users',{keyPath:'login'})
      users.createIndex('email','email',{unique:true})
    }
    request.onsuccess=()=>resolve(request.result)
    request.onerror=()=>reject(request.error)
  })
}
async function hash(password,salt){
  const bytes=new TextEncoder().encode(password)
  const key=await crypto.subtle.importKey('raw',bytes,'PBKDF2',false,['deriveBits'])
  const result=await crypto.subtle.deriveBits({name:'PBKDF2',salt,iterations:600000,hash:'SHA-256'},key,256)
  return Array.from(new Uint8Array(result)).join(',')
}
function findUser(db,id){
  return new Promise((resolve,reject)=>{
    const store=db.transaction('users').objectStore('users')
    const request=(id.includes('@')?store.index('email'):store).get(id)
    request.onsuccess=()=>resolve(request.result)
    request.onerror=()=>reject(request.error)
  })
}
function addUser(db,user){
  return new Promise((resolve,reject)=>{
    const tx=db.transaction('users','readwrite')
    tx.oncomplete=resolve
    tx.onabort=()=>reject(tx.error)
    tx.objectStore('users').add(user)
  })
}
form.onsubmit=async event=>{
  event.preventDefault()
  if(submit.disabled)return
  const inputs=Array.from(fields.querySelectorAll('input'))
  const invalid=inputs.filter(field=>!validate(field))
  if(invalid.length){invalid[0].focus();return}
  const values=Object.fromEntries(inputs.map(input=>[input.id,input.value.trim()]))
  const password=document.getElementById('password').value
  submit.disabled=change.disabled=true
  inputs.forEach(input=>input.readOnly=true)
  let db
  try{
    db=await database()
    if(mode==='register'){
      const salt=crypto.getRandomValues(new Uint8Array(16))
      const user={login:values.login.toLowerCase(),email:values.email.toLowerCase(),
        name:values.name,phone:values.phone,salt,digest:await hash(password,salt)}
      try{
        await addUser(db,user)
      }catch(e){
        if(e.name!=='ConstraintError')throw e
        const taken=await findUser(db,user.login)
        const field=document.getElementById(taken?'login':'email')
        error(field,taken?'Логин уже занят':'Почта уже используется')
        field.focus()
        return
      }
      render('done','Регистрация прошла успешно!')
    }else{
      const user=await findUser(db,values.account.toLowerCase())
      if(!user || user.digest!==await hash(password,user.salt)){
        notice.textContent='Проверьте логин или почту и пароль'
        return
      }
      render('done','Здравствуйте, '+user.name+'!')
    }
    title.focus()
  }catch(e){
    notice.textContent='Откройте страницу через HTTPS или localhost и разрешите хранение данных.'
  }finally{
    db?.close()
    submit.disabled=change.disabled=false
    inputs.forEach(input=>input.readOnly=false)
  }
}
render('register')
