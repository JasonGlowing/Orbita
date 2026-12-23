// Ночное небо и планета. Масштаб подстраивается под высоту формы.
const canvas = document.querySelector('canvas')
const ctx = canvas.getContext('2d')
function drawSky() {
  const w = canvas.clientWidth, h = canvas.clientHeight
  const scale = Math.min(devicePixelRatio, 3)
  canvas.width = w * scale
  canvas.height = h * scale
  ctx.scale(scale, scale)
  let seed = 41
  function random() {
    seed = seed * 16807 % 2147483647
    return seed / 2147483647
  }
  function gradient(y, end, colors) {
    const grad = ctx.createLinearGradient(0,y,0,end)
    colors.forEach((color,i)=>grad.addColorStop(i/(colors.length-1),color))
    return grad
  }
  function ellipse(x,y,a,b,color) {
    ctx.beginPath()
    ctx.ellipse(x,y,a,b,0,0,Math.PI*2)
    ctx.fillStyle = color
    ctx.fill()
  }
  ctx.fillStyle = gradient(0,h,['#161842','#383299','#8260e4','#ffacb7','#ffc39c'])
  ctx.fillRect(0,0,w,h)
  for(let i=0;i<w*h/800;i++){
    const x=random()*w, y=random()*h*.8, size=random()*1.45
    ellipse(x,y,size,size,'#ffffffaa')
    if(i%21===0){
      ellipse(x,y,1,6,'white')
      ellipse(x,y,5,1,'white')
    }
  }
  const compact = h<200
  if(!compact){
    for(const [x,y] of [[.23,.29],[.86,.19],[.71,.66]]){
      ctx.save()
      ctx.translate(x*w,y*h)
      ctx.rotate(-.56)
      const trail=ctx.createLinearGradient(0,0,105,0)
      trail.addColorStop(0,'white')
      trail.addColorStop(1,'#ffffff00')
      ellipse(50,0,52,1,trail)
      ellipse(0,0,2,2,'white')
      ctx.restore()
    }
  }
  ctx.save()
  const r=compact?43:w*.245
  ctx.translate(compact?w*.77:w*.51,h*.435)
  ctx.rotate(-.39)
  ctx.scale(r,r)
  ctx.shadowColor='#ffadce88'
  ctx.shadowBlur=42*scale
  ellipse(0,0,1,1,gradient(-1,1,['#fff4bf','#ffa997','#eb679e','#784bd1','#4734a4']))
  ctx.shadowBlur=0
  ctx.save()
  ctx.clip()
  for(let i=0;i<48;i++){
    ellipse(random()*2-1,random()*2-1,random(),random()*.05,'#fff5ce18')
  }
  ctx.restore()
  for(const [radius,width,color] of [[1.87,.012,'#ffe7ef'],[1.69,.13,'#fff1c8'],[1.53,.042,'#ffd3c6']]){
    ctx.beginPath()
    const angle=Math.acos(.96/radius)
    ctx.ellipse(0,0,radius,.205*radius,0,Math.PI+angle,2*Math.PI-angle,true)
    ctx.lineWidth=width
    ctx.strokeStyle=color
    ctx.stroke()
  }
  ctx.restore()
  if(compact)return
  ellipse(w*.19,h*.63,17,17,gradient(h*.63-17,h*.63+17,['#ffe3bd','#ef78a1','#8c52d8']))
  for(let layer=0;layer<4;layer++){
    const color=['#9c69bb','#6247a3','#362672','#171636'][layer]
    ctx.fillStyle=color
    ctx.beginPath()
    ctx.moveTo(0,h)
    let noise=0
    for(let x=0;x<=w;x++){
      noise=noise*.93+random()*3-1.5
      const y=h*(.745+.063*layer+.044*Math.sin(x/w*5+layer*2)+.018*Math.cos(x/w*13))+noise
      ctx.lineTo(x,y)
      if(layer>0 && random()<.28){
        const height=(random()+.25)*layer*layer*(2+4*Math.abs(x/w-.5))
        for(let j=0;j<4;j++){
          const base=y-j*height*.18, width=height*(.18-j*.032)
          ctx.lineTo(x-width,base)
          ctx.lineTo(x,base-height*.49)
          ctx.lineTo(x+width,base)
        }
        ctx.lineTo(x,y)
      }
    }
    ctx.lineTo(w,h)
    ctx.fill()
  }
}
new ResizeObserver(drawSky).observe(canvas)
