#!/usr/bin/env node
// VexMotion brand-asset generator — deterministic SVG output, zero dependencies (Node 18+).
// All text is drawn as vector paths (no fonts). Run from the repo root.
//
//   node project/scripts/generate-brand-assets.mjs all        # hero, release banner, buttons, divider, every header
//   node project/scripts/generate-brand-assets.mjs header <slug> "TEXT"          # project/assets/headers/<slug>.svg (54px)
//   node project/scripts/generate-brand-assets.mjs release-header <slug> "TEXT"  # project/assets/release/headers/<slug>.svg (42px)
//   node project/scripts/generate-brand-assets.mjs button <slug> "TEXT" [filled] # project/assets/buttons/<slug>.svg (46px)
//
// Brand: Vex cobalt #494FDF (dark #2B2F9E, light text #A9ADF5) on black. The V mark is
// the Vex logo, copied verbatim from the website repository
// (public/assets/brand/vex-v-cobalto.svg; also kept in project/assets/brand/) — never redrawn.
import { writeFileSync, mkdirSync } from 'node:fs';

export const ACC = '#494FDF';                 // Vex cobalt
export const ACC_DARK = '#2B2F9E';            // Vex cobalt, dark
export const ACC_LIGHT = '#A9ADF5';           // Vex cobalt, light text
export const GRAY = '#828994';                // static gray, legible on light + dark GitHub
export const T = { bg:'#000000', border:ACC_DARK, ink:'#FFFFFF', muted:ACC_LIGHT, rule:'#1E2160', accent:ACC };

// ——— the Vex V mark (verbatim path from vex-v-cobalto.svg, viewBox 0 0 1160 1080) ———
export const V_PATH = 'M40.00 40.00 L320.00 40.00 L427.49 380.00 L128.40 380.00 Z M141.40 430.00 L443.29 430.00 L500.20 610.00 L820.00 40.00 L1120.00 40.00 L580.00 1040.00 L300.00 1040.00 Z';
const V_BOX = { x:40, y:40, w:1080, h:1000 };   // the mark's own bounding box inside that viewBox
export const vWidth = h => h * V_BOX.w / V_BOX.h;
/** The V mark with its bounding box at (x, y), h tall. */
export function vMark(x, y, h, color) {
  return `<svg x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${vWidth(h).toFixed(1)}" height="${h.toFixed(1)}" viewBox="${V_BOX.x} ${V_BOX.y} ${V_BOX.w} ${V_BOX.h}"><path fill="${color}" d="${V_PATH}"/></svg>`;
}

// ——— stroke font (single-stroke engineered glyphs, cap height 100, y=0 top / 100 baseline) ———
// Used for the wordmark, headers, buttons, taglines, labels. Inherited from upstream Mental's generator.
export const F = {
'A':{w:70,l:[[[0,100],[35,0],[70,100]],[[13,68],[57,68]]]},
'B':{w:56,l:[[[0,0],[0,100]],[[0,0],[42,0],[54,10],[54,38],[42,48],[0,48]],[[42,48],[56,58],[56,90],[44,100],[0,100]]]},
'C':{w:64,l:[[[64,13],[51,0],[15,0],[0,14],[0,86],[15,100],[51,100],[64,87]]]},
'D':{w:64,l:[[[0,0],[42,0],[64,18],[64,82],[42,100],[0,100],[0,0]]]},
'E':{w:56,l:[[[56,0],[0,0],[0,100],[56,100]],[[0,48],[44,48]]]},
'F':{w:56,l:[[[56,0],[0,0],[0,100]],[[0,48],[42,48]]]},
'G':{w:66,l:[[[66,13],[53,0],[15,0],[0,14],[0,86],[15,100],[53,100],[66,87],[66,50],[40,50]]]},
'H':{w:62,l:[[[0,0],[0,100]],[[62,0],[62,100]],[[0,48],[62,48]]]},
'I':{w:14,l:[[[7,0],[7,100]]]},
'J':{w:48,l:[[[48,0],[48,84],[34,100],[13,100],[0,88]]]},
'K':{w:60,l:[[[0,0],[0,100]],[[58,0],[2,50]],[[22,36],[60,100]]]},
'L':{w:52,l:[[[0,0],[0,100],[52,100]]]},
'M':{w:84,l:[[[0,100],[0,0],[42,56],[84,0],[84,100]]]},
'N':{w:64,l:[[[0,100],[0,0],[64,100],[64,0]]]},
'O':{w:68,l:[[[20,0],[48,0],[68,16],[68,84],[48,100],[20,100],[0,84],[0,16],[20,0]]]},
'P':{w:58,l:[[[0,100],[0,0],[44,0],[58,12],[58,40],[44,52],[0,52]]]},
'Q':{w:68,l:[[[20,0],[48,0],[68,16],[68,84],[48,100],[20,100],[0,84],[0,16],[20,0]],[[46,72],[70,102]]]},
'R':{w:60,l:[[[0,100],[0,0],[44,0],[58,12],[58,40],[44,52],[0,52]],[[28,52],[60,100]]]},
'S':{w:58,l:[[[58,12],[46,0],[14,0],[2,11],[2,38],[13,48],[45,52],[56,62],[56,89],[44,100],[12,100],[0,88]]]},
'T':{w:60,l:[[[0,0],[60,0]],[[30,0],[30,100]]]},
'U':{w:62,l:[[[0,0],[0,84],[16,100],[46,100],[62,84],[62,0]]]},
'V':{w:66,l:[[[0,0],[33,100],[66,0]]]},
'W':{w:92,l:[[[0,0],[20,100],[46,30],[72,100],[92,0]]]},
'X':{w:62,l:[[[0,0],[62,100]],[[62,0],[0,100]]]},
'Y':{w:62,l:[[[0,0],[31,46],[62,0]],[[31,46],[31,100]]]},
'Z':{w:58,l:[[[0,0],[58,0],[0,100],[58,100]]]},
'0':{w:58,l:[[[16,0],[42,0],[58,14],[58,86],[42,100],[16,100],[0,86],[0,14],[16,0]]]},
'1':{w:24,l:[[[0,16],[20,0],[20,100]]]},
'2':{w:58,l:[[[2,12],[14,0],[46,0],[58,12],[58,36],[0,100],[58,100]]]},
'8':{w:58,l:[[[15,0],[43,0],[54,10],[54,38],[43,47],[15,47],[4,38],[4,10],[15,0]],[[13,47],[45,47],[58,58],[58,89],[46,100],[12,100],[0,89],[0,58],[13,47]]]},
'.':{w:12,l:[[[6,90],[6,100]]]},
',':{w:12,l:[[[7,88],[7,100],[2,110]]]},
'-':{w:40,l:[[[0,50],[40,50]]]},
'&':{w:66,l:[[[62,52],[24,96],[10,96],[2,88],[2,74],[46,32],[46,12],[36,0],[20,0],[10,10],[10,26],[64,96]]]},
};
// A missing glyph is authored in this style: straight segments + faceted corners, drawn on a
// 100-tall box starting at x=0, w = true bbox.

export function measure(t,cap,tr){const s=cap/100;let w=0;for(const ch of t){w+=(ch===' '?44:(F[ch]?F[ch].w:44))*s+tr;}return w-tr;}
export function drawText(t,x,y,cap,color,swU,tr){const s=cap/100;let cx=x,out='';for(const ch of t){if(ch===' '||!F[ch]){cx+=44*s+tr;continue;}for(const pl of F[ch].l){out+=`<polyline points="${pl.map(p=>((cx+p[0]*s).toFixed(1)+','+(y+(p[1]-100)*s).toFixed(1))).join(' ')}" fill="none" stroke="${color}" stroke-width="${(swU*s).toFixed(2)}" stroke-linecap="square" stroke-linejoin="round"/>`;}cx+=F[ch].w*s+tr;}return out;}
export const SVG=(w,h,body)=>`<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${body}</svg>`;
export const cutPanel=(x,y,w,h,c)=>`M${x+c},${y} H${x+w} V${y+h-c} L${x+w-c},${y+h} H${x} V${y+c} Z`;
const ruler=(w,h,n,sw)=>{let b='';for(let i=1;i<n;i++){const tx=(w/n)*i;b+=`<line x1="${tx}" y1="1.5" x2="${tx}" y2="7.5" stroke="${T.rule}" stroke-width="${sw}"/><line x1="${tx}" y1="${h-1.5}" x2="${tx}" y2="${h-7.5}" stroke="${T.rule}" stroke-width="${sw}"/>`;}return b;};

const NAME='VEXMOTION', TAG='CLASSIC COMBAT, ENGINEERED';

/** The lockup: V mark + VEXMOTION, the mark as tall as the letters. Returns {svg, w}. */
function lockup(x,base,cap,sw,tr,gap){
  const vw=vWidth(cap);
  return { svg: vMark(x,base-cap,cap,T.accent)+drawText(NAME,x+vw+gap,base,cap,T.ink,sw,tr), w: vw+gap+measure(NAME,cap,tr) };
}

export function hero(){
  const w=860,h=240,cap=54,sw=17,tr=9,gap=26,base=h*0.56;
  const lw=vWidth(cap)+gap+measure(NAME,cap,tr);
  let b=`<path d="${cutPanel(1.5,1.5,w-3,h-3,16)}" fill="${T.bg}" stroke="${T.border}" stroke-width="2"/>`+ruler(w,h,12,1.5);
  b+=lockup((w-lw)/2,base,cap,sw,tr,gap).svg;
  const tcap=13,ttr=6,tw=measure(TAG,tcap,ttr),ty=base+48,rl=48,rg=20,tx0=(w-tw)/2;
  b+=`<line x1="${tx0-rg-rl}" y1="${ty-tcap*0.42}" x2="${tx0-rg}" y2="${ty-tcap*0.42}" stroke="${T.border}" stroke-width="1.5"/>`;
  b+=`<line x1="${tx0+tw+rg}" y1="${ty-tcap*0.42}" x2="${tx0+tw+rg+rl}" y2="${ty-tcap*0.42}" stroke="${T.border}" stroke-width="1.5"/>`;
  b+=drawText(TAG,tx0,ty,tcap,T.muted,14,ttr);
  return SVG(w,h,b);
}
export function banner(){
  const w=860,h=120,cap=32,base=(h+cap)/2;
  let b=`<path d="${cutPanel(1.5,1.5,w-3,h-3,12)}" fill="${T.bg}" stroke="${T.border}" stroke-width="2"/>`+ruler(w,h,12,1.5);
  b+=lockup(42,base,cap,17,6,16).svg;
  const label='RELEASE',lcap=15,ltr=6.5,lw=measure(label,lcap,ltr),lx=w-42-lw,lbase=(h+lcap)/2;
  b+=`<line x1="${lx-24-52}" y1="${lbase-lcap*0.42}" x2="${lx-24}" y2="${lbase-lcap*0.42}" stroke="${T.border}" stroke-width="1.5"/>`;
  b+=drawText(label,lx,lbase,lcap,T.muted,15,ltr);
  return SVG(w,h,b);
}
export function header(text){        // 54px README section header
  const cap=20,tr=6.2,gap=14,h=54,vh=cap;
  const tw=measure(text,cap,tr),vw=vWidth(vh),w=Math.ceil(1+vw+gap+tw+4),base=(h+cap)/2;
  return SVG(w,h,vMark(1,base-vh,vh,ACC)+drawText(text,1+vw+gap,base,cap,ACC,15,tr));
}
export function releaseHeader(text){ // 42px release-notes header
  const cap=16,tr=5,gap=12,h=42,vh=cap;
  const tw=measure(text,cap,tr),vw=vWidth(vh),w=Math.ceil(1+vw+gap+tw+4),base=(h+cap)/2;
  return SVG(w,h,vMark(1,base-vh,vh,ACC)+drawText(text,1+vw+gap,base,cap,ACC,15,tr));
}
export function button(label,filled){ // 46px download/releases-style button
  const cap=13.5,tr=4,h=46,pad=26,tw=measure(label,cap,tr);
  const iconW=filled?12+15:0,w=Math.ceil(pad+iconW+tw+pad),base=(h+cap)/2;
  const shape=`M0,0 H${w} V${h-9} L${w-9},${h} H0 Z`;let b='';
  if(filled){
    b+=`<path d="${shape}" fill="${ACC}"/>`;const icx=pad+6,c='#FFFFFF';
    b+=`<line x1="${icx}" y1="15" x2="${icx}" y2="26" stroke="${c}" stroke-width="2.4" stroke-linecap="square"/>`;
    b+=`<polyline points="${icx-4.5},22 ${icx},27.5 ${icx+4.5},22" fill="none" stroke="${c}" stroke-width="2.4" stroke-linecap="square"/>`;
    b+=`<line x1="${icx-6}" y1="31.5" x2="${icx+6}" y2="31.5" stroke="${c}" stroke-width="2.4" stroke-linecap="square"/>`;
    b+=drawText(label,pad+iconW,base,cap,c,19,tr);
  } else {
    b+=`<path d="${shape}" fill="none" stroke="${GRAY}" stroke-width="2.5"/>`+drawText(label,pad,base,cap,GRAY,19,tr);
  }
  return SVG(w,h,b);
}
export function divider(){
  const w=260,h=22,cy=11,vh=14,vw=vWidth(vh);
  return SVG(w,h,`<line x1="0" y1="${cy}" x2="108" y2="${cy}" stroke="${GRAY}" stroke-width="1.6"/>`+vMark(130-vw/2,cy-vh/2,vh,ACC)+`<line x1="152" y1="${cy}" x2="260" y2="${cy}" stroke="${GRAY}" stroke-width="1.6"/>`);
}

/** Every README / release-notes header, slug → text (the README alt text, upper-cased). */
export const HEADERS = {
  'features':'FEATURES', 'getting-started':'GETTING STARTED', 'modern-legacy':'MODERN OR LEGACY KNOCKBACK',
  'presets':'KNOCKBACK PRESETS', 'faster':'FASTER THAN VANILLA', 'ingame':'IN-GAME MANAGEMENT',
  'configuration':'CONFIGURATION', 'ruleset':'THE 1.8 RULESET', 'faq':'FAQ', 'compatibility':'COMPATIBILITY',
  'developers':'FOR DEVELOPERS', 'metrics':'METRICS',
};
export const RELEASE_HEADERS = { 'changes':'CHANGES', 'fixes':'FIXES' };

// ——— CLI ———
const [,,cmd,a,b,c] = process.argv;
const put=(p,s)=>{mkdirSync(p.replace(/\/[^/]+$/,''),{recursive:true});writeFileSync(p,s+'\n');console.log('wrote',p);};
if (cmd==='all'){
  put('project/assets/hero.svg',hero());
  put('project/assets/release/banner.svg',banner());
  put('project/assets/buttons/download.svg',button('DOWNLOAD LATEST',true)); put('project/assets/buttons/releases.svg',button('ALL RELEASES',false));
  put('project/assets/divider.svg',divider());
  for (const [slug,text] of Object.entries(HEADERS)) put(`project/assets/headers/${slug}.svg`, header(text));
  for (const [slug,text] of Object.entries(RELEASE_HEADERS)) put(`project/assets/release/headers/${slug}.svg`, releaseHeader(text));
} else if (cmd==='header' && a && b) put(`project/assets/headers/${a}.svg`, header(b.toUpperCase()));
else if (cmd==='release-header' && a && b) put(`project/assets/release/headers/${a}.svg`, releaseHeader(b.toUpperCase()));
else if (cmd==='button' && a && b) put(`project/assets/buttons/${a}.svg`, button(b.toUpperCase(), c==='filled'));
else { console.log('usage: all | header <slug> "TEXT" | release-header <slug> "TEXT" | button <slug> "TEXT" [filled]'); process.exit(1); }
