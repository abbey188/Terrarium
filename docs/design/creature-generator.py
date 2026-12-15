import json

def art(P, w, h):
    H = lambda n: "{{" + P + n + "}}"
    r = lambda x,y,ww,hh,fill,extra="": f'<rect x="{x}" y="{y}" width="{ww}" height="{hh}" fill="{fill}"{extra}/>'
    s = []
    s.append(f'<svg width="{w}" height="{h}" viewBox="0 0 40 46" shape-rendering="crispEdges" aria-hidden="true" style="display:block;overflow:visible">')
    # aura behind
    s.append(f'<g opacity="{H("au")}"><rect x="2" y="12" width="36" height="32" fill="#F5C84B" opacity="0.10"/><rect x="4" y="10" width="32" height="36" fill="#F5C84B" opacity="0.10"/><rect x="0" y="16" width="40" height="24" fill="#F5C84B" opacity="0.08"/></g>')
    # shadow
    s.append(r(8,43,24,1,"#000",' opacity="0.28"'))
    s.append('<g transform="translate(4 8)">')
    s.append(f'<g class="{H("anim")}">')
    # feet
    s.append('<g fill="'+H("bodyD")+'">'+r(7,32,6,3,"inherit")+r(19,32,6,3,"inherit")+'</g>'.replace('fill="inherit"',''))
    s.append(f'<g fill="{H("bodyD")}"><rect x="7" y="31" width="18" height="1"/></g>')
    # ears up
    s.append(f'<g opacity="{H("eu")}" fill="{H("bodyC")}"><rect x="4" y="4" width="5" height="8"/><rect x="5" y="2" width="3" height="2"/><rect x="23" y="4" width="5" height="8"/><rect x="24" y="2" width="3" height="2"/><rect x="6" y="5" width="1" height="5" fill="#F08FB0" opacity="0.8"/><rect x="25" y="5" width="1" height="5" fill="#F08FB0" opacity="0.8"/></g>')
    s.append(f'<g opacity="{H("ep")}" fill="{H("bodyC")}"><rect x="5" y="0" width="3" height="2"/><rect x="24" y="0" width="3" height="2"/></g>')
    # ears droop
    s.append(f'<g opacity="{H("ed")}" fill="{H("bodyC")}"><rect x="0" y="13" width="4" height="7"/><rect x="28" y="13" width="4" height="7"/><rect x="1" y="14" width="1" height="4" fill="#F08FB0" opacity="0.8"/><rect x="30" y="14" width="1" height="4" fill="#F08FB0" opacity="0.8"/></g>')
    # body
    s.append(f'<g fill="{H("bodyC")}"><rect x="8" y="10" width="16" height="2"/><rect x="5" y="12" width="22" height="2"/><rect x="3" y="14" width="26" height="14"/></g>')
    s.append(f'<g fill="{H("bodyD")}"><rect x="5" y="28" width="22" height="2"/><rect x="7" y="30" width="18" height="2"/></g>')
    s.append(f'<g fill="{H("bodyL")}"><rect x="6" y="15" width="3" height="2"/><rect x="9" y="12" width="4" height="1"/></g>')
    # core
    s.append('<rect x="8" y="24" width="16" height="8" fill="#EF9F27" opacity="0.16"/><rect x="13" y="26" width="6" height="4" fill="#EF9F27"/><rect x="14" y="27" width="4" height="2" fill="#FAC775"/>')
    # cheeks
    s.append(f'<g fill="{H("cheekC")}" opacity="0.65"><rect x="6" y="22" width="3" height="2"/><rect x="23" y="22" width="3" height="2"/></g>')
    # eyes
    D = "#1A1440"
    s.append(f'<g opacity="{H("en")}" class="blink"><rect x="10" y="18" width="3" height="4" fill="{D}"/><rect x="19" y="18" width="3" height="4" fill="{D}"/><rect x="10" y="18" width="1" height="1" fill="#EDE9FF"/><rect x="19" y="18" width="1" height="1" fill="#EDE9FF"/></g>')
    s.append(f'<g opacity="{H("eb")}" fill="{D}"><rect x="9" y="16" width="2" height="1"/><rect x="11" y="15" width="2" height="1"/><rect x="19" y="15" width="2" height="1"/><rect x="21" y="16" width="2" height="1"/></g>')
    s.append(f'<g opacity="{H("eh")}" fill="{D}"><rect x="10" y="20" width="1" height="1"/><rect x="11" y="19" width="1" height="1"/><rect x="12" y="20" width="1" height="1"/><rect x="19" y="20" width="1" height="1"/><rect x="20" y="19" width="1" height="1"/><rect x="21" y="20" width="1" height="1"/></g>')
    s.append(f'<g opacity="{H("es")}" fill="#FFF3A0"><rect x="11" y="18" width="1" height="1"/><rect x="10" y="19" width="3" height="1"/><rect x="11" y="20" width="1" height="1"/><rect x="20" y="18" width="1" height="1"/><rect x="19" y="19" width="3" height="1"/><rect x="20" y="20" width="1" height="1"/></g>')
    s.append(f'<g opacity="{H("ew")}"><rect x="9" y="17" width="5" height="6" fill="#EDE9FF"/><rect x="18" y="17" width="5" height="6" fill="#EDE9FF"/><rect x="11" y="19" width="2" height="2" fill="{D}"/><rect x="20" y="19" width="2" height="2" fill="{D}"/></g>')
    s.append(f'<g opacity="{H("el")}" fill="{D}"><rect x="10" y="20" width="3" height="1"/><rect x="19" y="20" width="3" height="1"/></g>')
    s.append(f'<g opacity="{H("ek")}" fill="{D}"><rect x="9" y="19" width="5" height="1"/><rect x="18" y="19" width="5" height="1"/><rect x="10" y="20" width="3" height="2"/><rect x="19" y="20" width="3" height="2"/></g>')
    # mouths
    s.append(f'<g class="{H("msc")}" opacity="{H("ms")}" fill="{D}"><rect x="14" y="23" width="4" height="1"/><rect x="13" y="22" width="1" height="1"/><rect x="18" y="22" width="1" height="1"/></g>')
    s.append(f'<g class="{H("mgc")}" opacity="{H("mg")}"><rect x="13" y="22" width="6" height="3" fill="{D}"/><rect x="13" y="22" width="6" height="1" fill="#EDE9FF"/><rect x="15" y="24" width="2" height="1" fill="#F08FB0"/></g>')
    s.append(f'<g opacity="{H("mf")}" fill="{D}"><rect x="14" y="23" width="4" height="1"/></g>')
    s.append(f'<g opacity="{H("mr")}" fill="{D}"><rect x="14" y="22" width="4" height="1"/><rect x="13" y="23" width="1" height="1"/><rect x="18" y="23" width="1" height="1"/></g>')
    s.append(f'<g opacity="{H("mw")}" fill="{D}"><rect x="12" y="23" width="2" height="1"/><rect x="14" y="22" width="2" height="1"/><rect x="16" y="23" width="2" height="1"/><rect x="18" y="22" width="2" height="1"/></g>')
    s.append(f'<g opacity="{H("mo")}" fill="{D}"><rect x="15" y="22" width="2" height="3"/></g>')
    s.append(f'<g opacity="{H("mt")}"><rect x="13" y="21" width="6" height="1" fill="{D}"/><rect x="13" y="24" width="6" height="1" fill="{D}"/><rect x="13" y="22" width="6" height="2" fill="#EDE9FF"/><rect x="14" y="22" width="1" height="2" fill="{D}"/><rect x="16" y="22" width="1" height="2" fill="{D}"/><rect x="18" y="22" width="1" height="2" fill="{D}"/></g>')
    s.append(f'<g opacity="{H("msm")}" fill="{D}"><rect x="14" y="23" width="4" height="1"/><rect x="18" y="22" width="1" height="1"/></g>')
    # body-attached accessories
    s.append(f'<g opacity="{H("bd")}"><rect x="18" y="12" width="7" height="3" fill="#F3D9B1"/><rect x="20" y="12" width="3" height="3" fill="#FFF1D6"/><rect x="21" y="13" width="1" height="1" fill="#D9B27C"/></g>')
    s.append(f'<g opacity="{H("th")}"><rect x="18" y="24" width="9" height="2" fill="#EDE9FF"/><rect x="25" y="24" width="2" height="2" fill="#E5484D"/><rect x="20" y="24" width="1" height="1" fill="#9A93B8"/><rect x="22" y="24" width="1" height="1" fill="#9A93B8"/></g>')
    s.append(f'<g opacity="{H("sw")}" class="sweat"><rect x="26" y="12" width="2" height="3" fill="#4CC2FF"/><rect x="26" y="12" width="1" height="1" fill="#CFF0FF"/></g>')
    s.append(f'<g opacity="{H("ta")}"><g class="tear1"><rect x="9" y="22" width="1" height="2" fill="#4CC2FF"/></g><g class="tear2"><rect x="22" y="22" width="1" height="2" fill="#4CC2FF"/></g></g>')
    s.append('</g>')  # anim
    s.append('</g>')  # translate
    # floating items in outer coords
    s.append(f'<g opacity="{H("cl")}"><g class="cdrift"><rect x="11" y="0" width="8" height="1" fill="#8996B8"/><rect x="8" y="1" width="14" height="1" fill="#8996B8"/><rect x="6" y="2" width="18" height="2" fill="#8996B8"/><rect x="8" y="4" width="14" height="1" fill="#6B7799"/></g><g class="rain"><rect x="14" y="6" width="1" height="2" fill="#4CC2FF"/><rect x="19" y="7" width="1" height="2" fill="#4CC2FF"/><rect x="24" y="6" width="1" height="2" fill="#4CC2FF"/></g></g>')
    s.append(f'<g opacity="{H("ge")}" fill="#7FD18B"><g class="germ1"><rect x="1" y="14" width="2" height="2"/></g><g class="germ2"><rect x="36" y="20" width="2" height="2"/></g><g class="germ3"><rect x="2" y="28" width="2" height="2"/></g></g>')
    s.append(f'<g opacity="{H("zz")}" fill="#CFC8FF"><g class="zzz1"><rect x="31" y="8" width="3" height="1"/><rect x="33" y="9" width="1" height="1"/><rect x="32" y="10" width="1" height="1"/><rect x="31" y="11" width="3" height="1"/></g><g class="zzz2"><rect x="35" y="2" width="2" height="1"/><rect x="36" y="3" width="1" height="1"/><rect x="35" y="4" width="2" height="1"/></g></g>')
    s.append(f'<g opacity="{H("he")}" fill="#F08FB0"><g class="hr1"><rect x="2" y="12" width="1" height="1"/><rect x="4" y="12" width="1" height="1"/><rect x="1" y="13" width="5" height="2"/><rect x="2" y="15" width="3" height="1"/><rect x="3" y="16" width="1" height="1"/></g><g class="hr2"><rect x="34" y="16" width="1" height="1"/><rect x="36" y="16" width="1" height="1"/><rect x="33" y="17" width="5" height="2"/><rect x="34" y="19" width="3" height="1"/><rect x="35" y="20" width="1" height="1"/></g></g>')
    s.append(f'<g opacity="{H("sp")}" fill="#FFF3A0"><g class="tw1"><rect x="5" y="5" width="1" height="3"/><rect x="4" y="6" width="3" height="1"/><rect x="34" y="8" width="1" height="3"/><rect x="33" y="9" width="3" height="1"/></g><g class="tw2"><rect x="37" y="26" width="1" height="3"/><rect x="36" y="27" width="3" height="1"/><rect x="1" y="24" width="1" height="3"/><rect x="0" y="25" width="3" height="1"/></g></g>')
    s.append(f'<g opacity="{H("cf")}"><g class="confa"><rect x="6" y="2" width="2" height="2" fill="#FF6B8A"/><rect x="22" y="0" width="2" height="2" fill="#FFD23C"/><rect x="31" y="3" width="2" height="2" fill="#4CC2FF"/><rect x="14" y="4" width="2" height="2" fill="#7FD18B"/></g><g class="confb"><rect x="10" y="0" width="2" height="2" fill="#FFD23C"/><rect x="27" y="5" width="2" height="2" fill="#FF6B8A"/><rect x="18" y="1" width="2" height="2" fill="#B58CFF"/><rect x="35" y="1" width="2" height="2" fill="#7FD18B"/></g></g>')
    s.append(f'<g opacity="{H("ex")}" fill="#FFD23C"><g class="exb"><rect x="33" y="1" width="2" height="5"/><rect x="33" y="7" width="2" height="2"/></g></g>')
    s.append(f'<g opacity="{H("jl")}" fill="#CFC8FF"><g class="jit"><rect x="0" y="20" width="1" height="3"/><rect x="2" y="25" width="1" height="3"/><rect x="39" y="20" width="1" height="3"/><rect x="37" y="25" width="1" height="3"/></g></g>')
    s.append(f'<g opacity="{H("co")}"><rect x="34" y="39" width="4" height="4" fill="#EDE9FF"/><rect x="38" y="40" width="1" height="2" fill="#EDE9FF"/><rect x="35" y="40" width="2" height="1" fill="#8A5A3B"/><g class="twk" fill="#CFC8FF"><rect x="35" y="37" width="1" height="1"/><rect x="36" y="36" width="1" height="1"/></g></g>')
    s.append(f'<g opacity="{H("sn")}" fill="#EDE9FF"><g class="puff"><rect x="30" y="31" width="3" height="3"/><rect x="33" y="29" width="3" height="3"/><rect x="34" y="33" width="3" height="3"/><rect x="36" y="30" width="2" height="2"/></g></g>')
    s.append(f'<g opacity="{H("fd")}"><g class="seedgo"><rect x="36" y="30" width="2" height="2" fill="#5FCB71"/><rect x="36" y="29" width="1" height="1" fill="#2F7D4A"/></g></g>')
    s.append('</svg>')
    return "".join(s)

CSS = """
body{margin:0}
button{font:inherit;cursor:pointer;border:0;padding:0}
a{color:inherit;text-decoration:none}
@keyframes a1{0%,100%{transform:translateY(0)}50%{transform:translateY(-1px)}}
.a-breathe{animation:a1 2.4s steps(1,end) infinite}
@keyframes a2{0%,100%{transform:translateY(0)}50%{transform:translateY(-3px)}}
.a-bounce{animation:a2 .8s steps(1,end) infinite}
@keyframes a3{0%,100%{transform:translateY(0)}35%{transform:translateY(-7px)}65%{transform:translateY(0)}}
.a-jump{animation:a3 1s steps(2,end) infinite}
@keyframes a4{0%,100%{transform:translateX(0)}33%{transform:translateX(-1px)}66%{transform:translateX(1px)}}
.a-shiver{animation:a4 .3s steps(1,end) infinite}
@keyframes a5{0%,100%{transform:translate(0,0)}25%{transform:translate(1px,0)}75%{transform:translate(-1px,1px)}}
.a-wobble{animation:a5 1.4s steps(1,end) infinite}
@keyframes a6{0%{transform:translate(0,0)}20%{transform:translate(1px,-1px)}40%{transform:translate(-1px,0)}60%{transform:translate(1px,1px)}80%{transform:translate(-1px,-1px)}100%{transform:translate(0,0)}}
.a-jitter{animation:a6 .25s steps(1,end) infinite}
@keyframes a7{0%,100%{transform:translateY(1px)}50%{transform:translateY(2px)}}
.a-sleep{animation:a7 3.6s steps(1,end) infinite}
@keyframes a8{0%,100%{transform:translateY(1px)}50%{transform:translateY(2px)}}
.a-droop{animation:a8 3s steps(1,end) infinite}
@keyframes a9{0%,60%,100%{transform:translateX(0)}70%{transform:translateX(-3px)}80%{transform:translateX(1px)}}
.a-sneeze{animation:a9 1.8s steps(1,end) infinite}
@keyframes blinkk{0%,94%,100%{transform:scaleY(1)}96%,98%{transform:scaleY(.15)}}
.blink{transform-box:fill-box;transform-origin:50% 50%;animation:blinkk 4.8s steps(1,end) infinite}
@keyframes sweatk{0%{transform:translateY(0)}100%{transform:translateY(3px)}}
.sweat{animation:sweatk 1.2s steps(3,end) infinite}
@keyframes tearf{0%{transform:translateY(0);opacity:1}80%{transform:translateY(5px);opacity:1}100%{transform:translateY(6px);opacity:0}}
.tear1{animation:tearf 1.4s steps(5,end) infinite}.tear2{animation:tearf 1.4s steps(5,end) infinite;animation-delay:-.7s}
@keyframes rainf{0%{transform:translateY(0);opacity:1}100%{transform:translateY(9px);opacity:.3}}
.rain{animation:rainf .7s steps(4,end) infinite}
@keyframes drift{0%,100%{transform:translateX(0)}50%{transform:translateX(2px)}}
.cdrift{animation:drift 3.6s steps(2,end) infinite}
@keyframes germf{0%,100%{transform:translate(0,0)}33%{transform:translate(2px,-2px)}66%{transform:translate(-1px,-3px)}}
.germ1{animation:germf 2.4s steps(1,end) infinite}.germ2{animation:germf 2.4s steps(1,end) infinite;animation-delay:-.8s}.germ3{animation:germf 2.4s steps(1,end) infinite;animation-delay:-1.6s}
@keyframes zzf{0%{transform:translate(0,0);opacity:0}20%{opacity:1}100%{transform:translate(3px,-6px);opacity:0}}
.zzz1{animation:zzf 2.8s steps(6,end) infinite}.zzz2{animation:zzf 2.8s steps(6,end) infinite;animation-delay:-1.4s}
@keyframes hrf{0%{transform:translateY(0);opacity:0}20%{opacity:1}100%{transform:translateY(-8px);opacity:0}}
.hr1{animation:hrf 2.2s steps(6,end) infinite}.hr2{animation:hrf 2.2s steps(6,end) infinite;animation-delay:-1.1s}
@keyframes twkk{0%,100%{opacity:1}50%{opacity:.25}}
.tw1{animation:twkk 1.6s steps(1,end) infinite}.tw2{animation:twkk 1.6s steps(1,end) infinite;animation-delay:-.8s}
@keyframes twk2{0%,100%{opacity:1}50%{opacity:.6}}
.twk{animation:twk2 1.2s steps(1,end) infinite}
@keyframes conff{0%{transform:translateY(0);opacity:1}100%{transform:translateY(10px);opacity:0}}
.confa{animation:conff 1.4s steps(6,end) infinite}.confb{animation:conff 1.4s steps(6,end) infinite;animation-delay:-.7s}
@keyframes exk{0%,100%{transform:translateY(0)}50%{transform:translateY(-1px)}}
.exb{animation:exk .6s steps(1,end) infinite}
@keyframes jitk{0%,100%{opacity:1}50%{opacity:.2}}
.jit{animation:jitk .25s steps(1,end) infinite}
@keyframes puffk{0%,55%{opacity:0;transform:translateX(0)}60%{opacity:1}100%{opacity:0;transform:translateX(3px)}}
.puff{animation:puffk 1.8s steps(5,end) infinite}
@keyframes seedk{0%{transform:translateX(0);opacity:1}60%{transform:translateX(-14px);opacity:1}61%,100%{transform:translateX(-14px);opacity:0}}
.seedgo{animation:seedk 2s steps(7,end) infinite}
@keyframes chA{0%,58%{opacity:1}60%,100%{opacity:0}}
@keyframes chB{0%,58%{opacity:0}60%,100%{opacity:1}}
.chompOn{animation:chA 2s steps(1,end) infinite}.chompOff{animation:chB 2s steps(1,end) infinite}
@keyframes popin{from{transform:scale(.85);opacity:0}to{transform:scale(1);opacity:1}}
@media (prefers-reduced-motion: reduce){*{animation:none!important}}
"""

LOGIC = r"""
const MOODS = {
  ecstatic: { label: 'Ecstatic', sky: 4, sig: '24h up 8% or more, or a new 7-day high' },
  thriving: { label: 'Thriving', sky: 0, sig: '24h up 1% to 8% and 7d up' },
  relieved: { label: 'Relieved', sky: 1, sig: '24h up 1% or more, but 7d still down' },
  content: { label: 'Content', sky: 1, sig: '24h within 1% either way' },
  shrug: { label: 'Shrug', sky: 1, sig: '24h dip, but 7d still up' },
  worried: { label: 'Worried', sky: 2, sig: '24h down 1% to 5%' },
  sad: { label: 'Sad', sky: 3, sig: '24h down 5% or more' }
};
const HEALTH = {
  glowing: { label: 'Glowing', sig: 'Every holding GT Score 80 or higher' },
  healthy: { label: 'Healthy', sig: 'No flagged tokens' },
  queasy: { label: 'Queasy', sig: 'Under 15% of value in GT Score below 50' },
  sick: { label: 'Sick', sig: '15%+ in GT below 50, honeypot or freeze authority' }
};
const ENERGY = {
  sleepy: { label: 'Sleepy', sig: 'Night and 7d volatility low' },
  calm: { label: 'Calm', sig: 'Volatility in the middle third' },
  wired: { label: 'Wired', sig: '7d volatility in the top third' }
};
const MOMENT = {
  none: { label: 'None', sig: 'Nothing special happening' },
  cheer: { label: 'Cheer', sig: 'New 7-day high' },
  fed: { label: 'Fed', sig: 'Deposit detected: balance up, price flat' },
  sneeze: { label: 'Sneeze', sig: 'A GT Score below 50 token lands in the wallet' },
  curious: { label: 'Curious', sig: 'A trending or new pool is added as a seed' }
};
function flags(m, h, e, v) {
  const o = { bodyC: '#7F77DD', bodyD: '#6A62C8', bodyL: '#9A93EC', cheekC: '#F08FB0', anim: 'a-breathe', msc: 'x', mgc: 'x',
    eu: 1, ep: 0, ed: 0, en: 1, eh: 0, es: 0, eb: 0, ew: 0, el: 0, ek: 0,
    ms: 1, mg: 0, mf: 0, mr: 0, mw: 0, mo: 0, mt: 0, msm: 0,
    ta: 0, sw: 0, th: 0, ge: 0, bd: 0, zz: 0, he: 0, sp: 0, cf: 0, cl: 0, ex: 0, jl: 0, co: 0, au: 0, sn: 0, fd: 0 };
  const eyes = (k) => { o.en = o.eh = o.es = o.ew = o.el = o.ek = 0; o[k] = 1; };
  const mouth = (k) => { o.ms = o.mg = o.mf = o.mr = o.mw = o.mo = o.mt = o.msm = 0; o[k] = 1; };
  if (m === 'ecstatic') { o.bodyC = '#8F87F0'; o.bodyD = '#7A72E0'; o.bodyL = '#B0AAFF'; eyes('es'); mouth('mg'); o.sp = 1; o.cf = 1; o.he = 1; o.ep = 1; o.anim = 'a-jump'; }
  if (m === 'thriving') { eyes('eh'); mouth('ms'); o.he = 1; o.sp = 1; o.anim = 'a-bounce'; }
  if (m === 'relieved') { eyes('eh'); mouth('ms'); o.bd = 1; }
  if (m === 'content') { eyes('en'); mouth('ms'); }
  if (m === 'shrug') { eyes('en'); mouth('msm'); o.sw = 1; }
  if (m === 'worried') { eyes('en'); o.eb = 1; mouth('mo'); o.sw = 1; o.anim = 'a-shiver'; }
  if (m === 'sad') { eyes('en'); o.eb = 1; mouth('mr'); o.ta = 1; o.cl = 1; o.ed = 1; o.eu = 0; o.bodyC = '#6F69B8'; o.bodyD = '#5C57A0'; o.bodyL = '#8A84CC'; o.anim = 'a-droop'; }
  if (e === 'wired') { eyes('ew'); mouth('mt'); o.jl = 1; o.co = 1; o.ep = 1; o.eb = 0; o.sw = 0; o.anim = 'a-jitter'; }
  if (e === 'sleepy') { eyes('el'); mouth('mf'); o.zz = 1; o.eb = 0; o.sw = 0; o.cf = 0; o.sp = 0; o.he = 0; o.ta = 0; o.cl = 0; o.anim = 'a-sleep'; }
  if (h === 'glowing') { o.au = 1; o.sp = 1; }
  if (h === 'queasy') { o.cheekC = '#7FD18B'; o.ge = 1; if (o.ms || o.mg || o.msm) mouth('mw'); }
  if (h === 'sick') { o.bodyC = '#8DB89A'; o.bodyD = '#739E82'; o.bodyL = '#B3D6BC'; o.cheekC = '#6FCF7F'; if (e !== 'sleepy') eyes('ek'); mouth('mw'); o.th = 1; o.ge = 1; o.ed = 1; o.eu = 0; o.ep = 0; o.cl = 0; o.ta = 0; o.cf = 0; o.he = 0; o.sp = 0; o.eb = 0; o.sw = 1; o.jl = 0; o.co = 0; o.anim = (e === 'sleepy') ? 'a-sleep' : 'a-wobble'; }
  if (v === 'cheer') { o.bodyC = '#8F87F0'; o.bodyD = '#7A72E0'; o.bodyL = '#B0AAFF'; o.cheekC = '#F08FB0'; eyes('es'); mouth('mg'); o.cf = 1; o.he = 1; o.sp = 1; o.ep = 1; o.eu = 1; o.ed = 0; o.th = 0; o.ge = 0; o.zz = 0; o.sw = 0; o.eb = 0; o.ta = 0; o.cl = 0; o.anim = 'a-jump'; }
  if (v === 'fed') { eyes('eh'); mouth('ms'); o.mg = 1; o.msc = 'chompOff'; o.mgc = 'chompOn'; o.fd = 1; o.he = 1; o.zz = 0; o.eb = 0; o.sw = 0; o.anim = 'a-bounce'; }
  if (v === 'sneeze') { eyes('el'); mouth('mo'); o.sn = 1; o.ge = 1; o.ed = 1; o.eu = 0; o.ep = 0; o.zz = 0; o.anim = 'a-sneeze'; }
  if (v === 'curious') { eyes('ew'); mouth('mo'); o.ex = 1; o.ep = 1; o.eu = 1; o.ed = 0; o.zz = 0; o.eb = 0; o.sw = 0; o.anim = 'a-bounce'; }
  return o;
}
const SKY_DAY = [['#6EC6FF', '#9ADBFF', '#BFE9FF'], ['#8FB8D8', '#B3D0E6', '#D6E6F2'], ['#7A8FA3', '#93A4B4', '#A9B7C2'], ['#2E3550', '#414A66', '#55607A'], ['#7FD0F5', '#BCDDF3', '#F6E3F0']];
const SKY_NIGHT = [['#14122E', '#1B1840', '#25205A'], ['#1A1A38', '#232448', '#2D2E58'], ['#161A30', '#1E2440', '#283050'], ['#0E1020', '#161A30', '#202640'], ['#10163A', '#17204A', '#1F2E5C']];
"""

# ---------------- interactive board ----------------
def board_interactive():
    head = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Creature</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link href="https://fonts.googleapis.com/css2?family=Doto:wght@400;700&family=Inter:wght@400;500;600&family=Pixelify+Sans:wght@400;600&display=swap" rel="stylesheet">
<style>""" + CSS + """</style>
</helmet>
"""
    body = """<div style="width:390px;height:844px;box-sizing:border-box;position:relative;overflow:hidden;background:{{t.bg}};color:{{t.text}};font-family:Inter,system-ui,sans-serif">
  <div style="position:absolute;top:0;left:0;right:0;height:64px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;box-sizing:border-box">
    <a href="Main.dc.html" aria-label="Back to Home" style="display:flex;align-items:center;gap:6px;height:44px;color:{{t.text2}};font-size:15px;font-weight:600">
      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 5l-7 7 7 7"/></svg>
      Home
    </a>
    <div style="display:flex;align-items:center;gap:8px">
      <span style="display:flex;align-items:center;height:32px;padding:0 12px;border-radius:16px;border:1px solid {{t.border}};font-size:13px;color:{{t.muted}}">Sample data</span>
      <button aria-label="Toggle day and night" onClick="{{toggleTime}}" style="width:44px;height:44px;border-radius:22px;background:{{t.card}};border:1px solid {{t.border}};color:{{t.text}};display:flex;align-items:center;justify-content:center">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z"/></svg>
      </button>
    </div>
  </div>

  <div style="position:absolute;left:16px;right:16px;top:64px;height:292px;border-radius:24px;overflow:hidden;border:2px solid {{t.accent}};background:linear-gradient(180deg,{{sky0}} 0%,{{sky1}} 60%,{{sky2}} 100%)">
    <div style="position:absolute;left:0;right:0;bottom:0;height:34px;background:{{ground}};border-top:3px solid {{groundTop}}"></div>
    <div style="position:absolute;left:0;right:0;top:10px;display:flex;justify-content:center">
      <span style="display:flex;align-items:center;gap:8px;height:30px;padding:0 14px;border-radius:15px;background:rgba(14,11,26,0.55);color:#FFFFFF;font-size:13px;font-weight:600">{{headline}}</span>
    </div>
    <div style="position:absolute;left:0;right:0;bottom:10px;display:flex;justify-content:center">
      """ + art("o.", 240, 276) + """
    </div>
  </div>

  <div style="position:absolute;left:16px;right:16px;top:364px;display:flex;flex-direction:column;gap:2px">
    <div style="font-size:12px;color:{{t.muted}};font-weight:600;letter-spacing:.4px">{{layerLine}}</div>
    <div style="font-size:14px;color:{{t.text2}}">{{whyLine}}</div>
  </div>

  <div style="position:absolute;left:16px;right:16px;top:416px;display:flex;flex-direction:column;gap:10px">
    <div style="font-size:12px;font-weight:700;letter-spacing:.6px;color:{{t.muted}}">MOOD <span style="font-weight:500">24h and 7d</span></div>
    <div style="display:flex;flex-wrap:wrap;gap:6px">
      <sc-for list="{{moods}}" as="cm" hint-placeholder-count="7">
        <button aria-pressed="{{cm.pressed}}" onClick="{{cm.pick}}" style="height:36px;padding:0 12px;border-radius:12px;font-size:13px;font-weight:600;border:1px solid {{cm.bd}};background:{{cm.bg}};color:{{cm.fg}}">{{cm.label}}</button>
      </sc-for>
    </div>
    <div style="font-size:12px;font-weight:700;letter-spacing:.6px;color:{{t.muted}};margin-top:4px">HEALTH <span style="font-weight:500">token risk</span></div>
    <div style="display:flex;flex-wrap:wrap;gap:6px">
      <sc-for list="{{healths}}" as="ch" hint-placeholder-count="4">
        <button aria-pressed="{{ch.pressed}}" onClick="{{ch.pick}}" style="height:36px;padding:0 12px;border-radius:12px;font-size:13px;font-weight:600;border:1px solid {{ch.bd}};background:{{ch.bg}};color:{{ch.fg}}">{{ch.label}}</button>
      </sc-for>
    </div>
    <div style="font-size:12px;font-weight:700;letter-spacing:.6px;color:{{t.muted}};margin-top:4px">ENERGY <span style="font-weight:500">volatility</span></div>
    <div style="display:flex;flex-wrap:wrap;gap:6px">
      <sc-for list="{{energies}}" as="ce" hint-placeholder-count="3">
        <button aria-pressed="{{ce.pressed}}" onClick="{{ce.pick}}" style="height:36px;padding:0 12px;border-radius:12px;font-size:13px;font-weight:600;border:1px solid {{ce.bd}};background:{{ce.bg}};color:{{ce.fg}}">{{ce.label}}</button>
      </sc-for>
    </div>
    <div style="font-size:12px;font-weight:700;letter-spacing:.6px;color:{{t.muted}};margin-top:4px">MOMENT <span style="font-weight:500">one-offs</span></div>
    <div style="display:flex;flex-wrap:wrap;gap:6px">
      <sc-for list="{{moments}}" as="cv" hint-placeholder-count="5">
        <button aria-pressed="{{cv.pressed}}" onClick="{{cv.pick}}" style="height:36px;padding:0 12px;border-radius:12px;font-size:13px;font-weight:600;border:1px solid {{cv.bd}};background:{{cv.bg}};color:{{cv.fg}}">{{cv.label}}</button>
      </sc-for>
    </div>
  </div>
</div>
</x-dc>
"""
    script = """<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":390,"height":844}}'>
class Component extends DCLogic {
  constructor(props) {
    super(props);
    const hr = new Date().getHours();
    this.state = { m: 'thriving', h: 'healthy', e: 'calm', v: 'none', time: (hr >= 6 && hr < 18) ? 'day' : 'night' };
  }
  renderVals() {
    const s = this.state;
    const day = s.time === 'day';
""" + LOGIC + """
    const t = day
      ? { bg: '#F6F3FF', card: '#FFFFFF', border: '#E3DCFA', text: '#1D1738', text2: '#4A4375', muted: '#6B6590', accent: '#5B4BDB' }
      : { bg: '#0E0B1A', card: '#1B1633', border: '#2A2450', text: '#EDE9FF', text2: '#B7B0DD', muted: '#9A93B8', accent: '#6C5CE7' };
    const o = flags(s.m, s.h, s.e, s.v);
    const sky = (day ? SKY_DAY : SKY_NIGHT)[MOODS[s.m].sky];
    let headline = MOODS[s.m].label, why = MOODS[s.m].sig;
    if (s.e === 'wired' || s.e === 'sleepy') { headline = ENERGY[s.e].label; why = ENERGY[s.e].sig; }
    if (s.h === 'sick' || s.h === 'queasy') { headline = HEALTH[s.h].label; why = HEALTH[s.h].sig; }
    if (s.h === 'glowing') { headline = 'Glowing'; why = HEALTH.glowing.sig; }
    if (s.v !== 'none') { headline = MOMENT[s.v].label; why = MOMENT[s.v].sig; }
    const mk = (map, key, cur, setter) => Object.keys(map).map((k) => ({
      label: map[k].label, pressed: cur === k,
      bg: cur === k ? t.accent : t.card, fg: cur === k ? '#FFFFFF' : t.text2, bd: cur === k ? t.accent : t.border,
      pick: () => this.setState({ [key]: k })
    }));
    return {
      t: t, o: o, sky0: sky[0], sky1: sky[1], sky2: sky[2],
      ground: day ? '#4CAF50' : '#2E6B45', groundTop: day ? '#2F8F3A' : '#3F9B5A',
      headline: headline,
      layerLine: 'MOOD ' + MOODS[s.m].label.toUpperCase() + '  ·  HEALTH ' + HEALTH[s.h].label.toUpperCase() + '  ·  ENERGY ' + ENERGY[s.e].label.toUpperCase(),
      whyLine: why,
      moods: mk(MOODS, 'm', s.m), healths: mk(HEALTH, 'h', s.h), energies: mk(ENERGY, 'e', s.e), moments: mk(MOMENT, 'v', s.v),
      toggleTime: () => this.setState({ time: this.state.time === 'night' ? 'day' : 'night' })
    };
  }
}
</script>
</body>
</html>
"""
    return head + body + script

# ---------------- sheet board ----------------
def board_sheet():
    head = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Character sheet</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link href="https://fonts.googleapis.com/css2?family=Doto:wght@400;700&family=Inter:wght@400;500;600&family=Pixelify+Sans:wght@400;600&display=swap" rel="stylesheet">
<style>""" + CSS + """</style>
</helmet>
"""
    body = """<div style="width:1240px;height:1370px;box-sizing:border-box;position:relative;overflow:hidden;background:#0E0B1A;color:#EDE9FF;font-family:Inter,system-ui,sans-serif;padding:40px">
  <div style="display:flex;align-items:baseline;justify-content:space-between">
    <div style="font-family:'Pixelify Sans',monospace;font-size:34px;font-weight:600">Character states</div>
    <div style="font-size:14px;color:#9A93B8">One creature, four layers. Priority when they collide: Moment, then Sick, then Sleepy or Wired, then Mood.</div>
  </div>

  <div style="margin-top:24px;display:flex;flex-wrap:wrap;gap:20px">
    <sc-for list="{{cells}}" as="c" hint-placeholder-count="18">
      <div style="width:176px;box-sizing:border-box;border-radius:20px;border:1px solid #2A2450;background:#1B1633;overflow:hidden;display:flex;flex-direction:column">
        <div style="height:170px;position:relative;background:linear-gradient(180deg,{{c.sky0}} 0%,{{c.sky2}} 100%);display:flex;align-items:flex-end;justify-content:center;padding-bottom:6px;box-sizing:border-box">
          <div style="position:absolute;left:0;right:0;bottom:0;height:16px;background:#2E6B45;border-top:2px solid #3F9B5A"></div>
          <div style="position:absolute;left:8px;top:8px;height:22px;display:flex;align-items:center;padding:0 8px;border-radius:11px;background:rgba(14,11,26,0.6);color:#FFFFFF;font-size:10.5px;font-weight:700;letter-spacing:.6px">{{c.layer}}</div>
          <div style="position:relative">
            """ + art("c.o.", 120, 138) + """
          </div>
        </div>
        <div style="padding:10px 12px 12px;display:flex;flex-direction:column;gap:4px">
          <div style="font-family:'Pixelify Sans',monospace;font-size:18px;font-weight:600">{{c.label}}</div>
          <div style="font-size:12px;line-height:16px;color:#B7B0DD">{{c.sig}}</div>
          <div style="font-family:ui-monospace,Menlo,monospace;font-size:10px;line-height:14px;color:#9A93B8">{{c.src}}</div>
        </div>
      </div>
    </sc-for>
  </div>

  <div style="margin-top:28px;border-radius:20px;border:1px solid #2A2450;background:#1B1633;padding:20px 24px">
    <div style="font-family:'Pixelify Sans',monospace;font-size:20px;font-weight:600;margin-bottom:10px">Where each signal comes from</div>
    <div style="display:flex;flex-direction:column;gap:8px;font-size:13px;line-height:18px">
      <sc-for list="{{signals}}" as="r" hint-placeholder-count="5">
        <div style="display:flex;gap:16px"><div style="width:130px;flex:none;font-weight:700;color:#CFC8FF">{{r.k}}</div><div style="width:430px;flex:none;color:#B7B0DD">{{r.how}}</div><div style="flex:1;font-family:ui-monospace,Menlo,monospace;font-size:11.5px;color:#9A93B8">{{r.api}}</div></div>
      </sc-for>
    </div>
    <div style="margin-top:12px;font-size:12px;color:#9A93B8">Cache: prices 60s, daily candles 6h, token info 24h. Data provided by CoinGecko.</div>
  </div>
</div>
</x-dc>
"""
    script = """<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":1240,"height":1370}}'>
class Component extends DCLogic {
  constructor(props) { super(props); this.state = {}; }
  renderVals() {
""" + LOGIC + """
    const SRC = {
      ecstatic: 'change24h >= 8 or close > max(prev 7d)', thriving: 'change24h 1..8 and change7d >= 0', relieved: 'change24h >= 1 and change7d < -3',
      content: 'abs(change24h) < 1', shrug: 'change24h -1..-5 and change7d > 3', worried: 'change24h -1..-5', sad: 'change24h <= -5',
      glowing: 'min(gt_score) >= 80', healthy: 'riskShare = 0', queasy: '0 < riskShare < 15%', sick: 'riskShare >= 15% or is_honeypot or freeze_authority',
      sleepy: 'night and volatility14d < p33', calm: 'p33 <= volatility14d <= p66', wired: 'volatility14d > p66',
      cheer: 'new 7d high on portfolio value', fed: 'Helius balance up, price change does not explain it', sneeze: 'new token with gt_score < 50 appears', curious: 'trending_pools or new_pools item planted as a seed'
    };
    const cells = [];
    const add = (layer, m, h, e, v, label, sig, src, sky) => cells.push({ layer: layer, o: flags(m, h, e, v), label: label, sig: sig, src: src, sky0: SKY_DAY[sky][0], sky2: SKY_DAY[sky][2] });
    Object.keys(MOODS).forEach((k) => add('MOOD', k, 'healthy', 'calm', 'none', MOODS[k].label, MOODS[k].sig, SRC[k], MOODS[k].sky));
    ['glowing', 'queasy', 'sick'].forEach((k) => add('HEALTH', 'content', k, 'calm', 'none', HEALTH[k].label, HEALTH[k].sig, SRC[k], 1));
    ['sleepy', 'wired'].forEach((k) => add('ENERGY', 'content', 'healthy', k, 'none', ENERGY[k].label, ENERGY[k].sig, SRC[k], k === 'sleepy' ? 1 : 0));
    ['cheer', 'fed', 'sneeze', 'curious'].forEach((k) => add('MOMENT', 'content', 'healthy', 'calm', k, MOMENT[k].label, MOMENT[k].sig, SRC[k], 0));
    const signals = [
      { k: 'change24h', how: 'Value-weighted 24h move of current holdings', api: '/onchain/networks/solana/tokens/multi/{addresses}  ->  price_change_percentage.h24' },
      { k: 'change7d', how: 'Same holdings, close today vs 7 days ago (deposits excluded)', api: '/onchain/networks/solana/pools/{pool}/ohlcv/day?limit=8' },
      { k: 'riskShare', how: 'Share of wallet value in tokens that are risky', api: '/onchain/networks/solana/tokens/{address}/info  ->  gt_score, is_honeypot, freeze_authority' },
      { k: 'volatility14d', how: 'Stdev of daily returns, last 14 days, value-weighted, ranked in thirds', api: '/onchain/networks/solana/pools/{pool}/ohlcv/day?limit=15' },
      { k: 'moments', how: 'Deposits from balance deltas, seeds from discovery, highs from candles', api: 'Helius /v1/wallet/{wallet}/balances, /onchain/networks/solana/trending_pools, /new_pools' }
    ];
    return { cells: cells, signals: signals };
  }
}
</script>
</body>
</html>
"""
    return head + body + script

open('/home/claude/terrarium/project/Creature.dc.html','w').write(board_interactive())
open('/home/claude/terrarium/project/CreatureSheet.dc.html','w').write(board_sheet())
print("ok")
