const fs = require('fs');
const path = require('path');
const { spawnSync, execFileSync } = require('child_process');
const dir = path.resolve('artifacts/mvp');
const edit = path.join(dir, 'edicao'); fs.mkdirSync(edit, {recursive:true});
const chapters = JSON.parse(fs.readFileSync(path.join(dir,'cenas.json'),'utf8'));
const mapFile = process.argv[2];
const audio = mapFile ? JSON.parse(fs.readFileSync(mapFile,'utf8')) : {};
const preview = !mapFile;
const narration = [...fs.readFileSync('docs/apresentacao/ROTEIRO_MVP.md','utf8').matchAll(/^> (.+)$/gm)].map(m=>m[1]);
const planned = [20,25,40,25,20,40,30,20];
const summaries = [
 ['Fluxo real entre duas contas', 'Dados fictícios salvos no banco', 'Cadastro → pesquisa → contato → recuperação'],
 ['Acesso com a conta de William', 'Credenciais verificadas pelo servidor', 'Identidade vinculada aos anúncios'],
 ['Campos obrigatórios são validados', 'Título, categoria, local, data e descrição', 'Publicação salva no servidor'],
 ['Consulta pela conta de Alan', 'Pesquisa pelo título do objeto', 'Descrição, categoria, local e data'],
 ['Perfil público do anunciante', 'Anúncios vinculados à conta', 'Sem edição por outra pessoa'],
 ['Alan envia uma mensagem', 'William recebe e responde', 'Resposta disponível na outra conta'],
 ['Confirmação pelo anunciante', 'Estado atualizado no servidor', 'Anúncio encerrado para edição'],
 ['Nova consulta ao servidor', 'Estado de recuperação preservado', 'Próxima etapa: avaliação com usuários'],
];
const titles = ['Apresentação\ndo MVP','Autenticação e\nidentificação','Validação e\ncadastro de item','Consulta entre\nusuários e pesquisa','Perfil público\ne permissões','Mensagens\nentre usuários','Confirmação\nda recuperação','Persistência\ndas informações'];
function run(args) { const result = spawnSync('ffmpeg',['-hide_banner','-loglevel','error','-y',...args],{encoding:'utf8'}); if(result.status !== 0) throw new Error(result.stderr); }
function duration(file) { return Number(execFileSync('ffprobe',['-v','error','-show_entries','format=duration','-of','default=noprint_wrappers=1:nokey=1',file],{encoding:'utf8'}).trim()); }
function time(s) { const c = Math.round(s*100); return Math.floor(c/360000)+':'+String(Math.floor(c/6000)%60).padStart(2,'0')+':'+String(Math.floor(c/100)%60).padStart(2,'0')+'.'+String(c%100).padStart(2,'0'); }
function escape(s) { return s.replace(/\\/g,'\\\\').replace(/[{}]/g,'').replace(/\n/g,'\\N'); }
function wrap(s, max=44) { const lines=['']; for(const word of s.split(/\s+/)) { if(lines.at(-1).length + word.length > max) lines.push(word); else lines[lines.length-1] += (lines.at(-1) ? ' ' : '')+word; } return lines.join('\n'); }
const durations = planned.map((v,i)=>preview ? v : Math.max(duration(path.resolve(audio[String(i+1)]))+0.8, chapters.filter(c=>c.id===i+1).reduce((sum,c)=>sum+c.duration,0)));
const total=durations.reduce((a,b)=>a+b,0);
if(total>240 || (!preview && total<120)) throw new Error('Duração final prevista '+total.toFixed(1)+'s fora do intervalo de 2 a 4 minutos. Revisar os áudios antes de renderizar.');
const outputs=[]; let elapsed=0;
for(let id=1;id<=8;id++) {
 const clips=chapters.filter(c=>c.id===id); const parts=[];
 for(let k=0;k<clips.length;k++) {
  const c=clips[k], file=path.join(edit,`cena-${id}-parte-${k}.mp4`);
  run(['-ss',String(Math.max(0,c.start)),'-i',path.join(dir,'brutos',c.source),'-t',String(Math.max(0.35,c.duration-1.2)),'-an','-vf','fps=30,setsar=1','-c:v','libx264','-preset','veryfast','-crf','20',file]); parts.push(file);
 }
 const list=path.join(edit,`cena-${id}-partes.txt`);fs.writeFileSync(list,parts.map(f=>"file '"+f.replace(/\\/g,'/')+"'").join('\n'));
 const joined=path.join(edit,`cena-${id}-base.mp4`);run(['-f','concat','-safe','0','-i',list,'-c','copy',joined]);
 const d=durations[id-1];
 const ass = `[Script Info]\nScriptType: v4.00+\nPlayResX: 1920\nPlayResY: 1080\nWrapStyle: 0\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\nStyle: Base,Arial,34,&H00FFFFFF,&H00FFFFFF,&H00101D3C,&H00000000,0,0,0,0,100,100,0,0,1,0,0,7,100,1000,80,1\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n`;
 const end=time(d); const event=(text,x,y,size,color='FFFFFF',bold=0)=>`Dialogue: 0,0:00:00.00,${end},Base,,0,0,0,,{\\an7\\pos(${x},${y})\\fs${size}\\c&H${color}&\\b${bold}}${escape(text)}\n`;
 let subtitles=ass+event('ACHADOS & PERDIDOS',100,95,32,'FFCC8B',1)+event('DEMONSTRAÇÃO FUNCIONAL',100,150,24,'FFCC8B')+event(titles[id-1],100,260,62,'FFFFFF',1)+event('CENA '+String(id).padStart(2,'0')+'  •  '+clips[0].narrator,100,440,26,'FFCC8B')+event('Ambiente de demonstração • dados fictícios',100,965,23,'D3C3B1');
 if(preview)subtitles+=event('PRÉVIA VISUAL — ÁUDIOS PENDENTES',100,1010,21,'8BC5FF',1);
 if (preview) {
  const sentences=narration[id-1].match(/[^.!?]+[.!?]?/g).map(t=>t.trim()).filter(Boolean);
  const words=sentences.map(s=>s.split(/\s+/).length);const all=words.reduce((a,b)=>a+b,0);let start=0;
  for(let n=0;n<sentences.length;n++){const stop=start+d*words[n]/all;subtitles+=`Dialogue: 1,${time(start)},${time(stop)},Base,,0,0,0,,{\\an7\\pos(100,570)\\fs36}${escape(wrap(sentences[n]))}\n`;start=stop;}
 } else {
  summaries[id-1].forEach((line,index) => { subtitles += event(wrap(line,39),100,575+index*110,34,'FFFFFF'); });
 }
 const assFile=path.join(edit,`cena-${id}.ass`); fs.writeFileSync(assFile,subtitles);
 const relative=path.relative(process.cwd(),assFile).replace(/\\/g,'/');
 const output=path.join(edit,`cena-${id}.mp4`);
 const args=['-i',joined];
 if(preview)args.push('-f','lavfi','-i','anullsrc=r=48000:cl=stereo');else args.push('-i',path.resolve(audio[String(id)]));
 args.push('-filter_complex',`[0:v]tpad=stop_mode=clone:stop_duration=${d},trim=duration=${d},scale=430:1000,setsar=1,pad=1920:1080:1230:40:color=0x102447,ass=${relative}[v];[1:a]aresample=48000,${preview?'':'loudnorm=I=-16:TP=-1.5:LRA=11,'}apad,atrim=duration=${d}[a]`,'-map','[v]','-map','[a]','-t',String(d),'-c:v','libx264','-preset','veryfast','-crf','22','-pix_fmt','yuv420p','-c:a','aac','-b:a','160k','-ar','48000','-ac','2',output);
 run(args);outputs.push(output);elapsed+=d;console.log('RENDERIZADA CENA '+id+' ('+d.toFixed(1)+'s)');
}
const finalList=path.join(edit,'sequencia.txt');fs.writeFileSync(finalList,outputs.map(f=>"file '"+f.replace(/\\/g,'/')+"'").join('\n'));
const final=path.join(dir,preview?'MVP_PREVIA_SEM_NARRACAO.mp4':'MVP_ACHADOS_E_PERDIDOS.mp4');run(['-f','concat','-safe','0','-i',finalList,'-c','copy','-movflags','+faststart',final]);
fs.writeFileSync(path.join(dir,'montagem.json'),JSON.stringify({preview,total,durations,output:final,audio},null,2));console.log(JSON.stringify({output:final,duration:duration(final),preview}));
