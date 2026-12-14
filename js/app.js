const API = window.NSTIRA_API_URL || "http://localhost:8080/api";
const slides = [...document.querySelectorAll(".hero-slide")];
const dots = [...document.querySelectorAll(".slide-dots button")];
let activeSlide = 0, slideTimer;
function showSlide(index){
  activeSlide = (index + slides.length) % slides.length;
  slides.forEach((s,i)=>s.classList.toggle("active",i===activeSlide));
  dots.forEach((d,i)=>d.classList.toggle("active",i===activeSlide));
}
function restartSlideshow(){clearInterval(slideTimer);slideTimer=setInterval(()=>showSlide(activeSlide+1),5500)}
dots.forEach((dot,i)=>dot.addEventListener("click",()=>{showSlide(i);restartSlideshow()}));
restartSlideshow();

const eventsBackgroundVideo=document.querySelector(".events-background-video");
if(eventsBackgroundVideo)eventsBackgroundVideo.playbackRate=0.85;

const menuToggle=document.querySelector(".menu-toggle");
menuToggle?.addEventListener("click",()=>{const nav=document.querySelector(".nav-links");nav.classList.toggle("open");menuToggle.setAttribute("aria-expanded",nav.classList.contains("open"))});
document.querySelectorAll(".nav-links a").forEach(a=>a.addEventListener("click",()=>document.querySelector(".nav-links").classList.remove("open")));
document.getElementById("year").textContent=new Date().getFullYear();

const galleryGrid=document.querySelector(".gallery-grid");
if(galleryGrid&&"IntersectionObserver" in window){
 galleryGrid.classList.add("is-reveal-enabled");
 const galleryObserver=new IntersectionObserver((entries,observer)=>entries.forEach(entry=>{
  if(entry.isIntersecting){entry.target.classList.add("is-visible");observer.unobserve(entry.target)}
 }),{threshold:.15});
 galleryGrid.querySelectorAll("img").forEach((image,index)=>{
  image.style.setProperty("--gallery-order",index);
  galleryObserver.observe(image);
 });
}

// Animated equalizer bars
const eq=document.querySelector(".equalizer");
for(let i=0;i<75;i++){const bar=document.createElement("i");bar.style.setProperty("--h",`${8+Math.random()*65}px`);bar.style.setProperty("--h2",`${5+Math.random()*85}px`);bar.style.animationDelay=`${Math.random()}s`;eq.appendChild(bar)}

// Subtle Three.js particles (gracefully skipped if CDN unavailable)
(function(){
 const canvas=document.getElementById("particles");
 if(!window.THREE || !canvas)return;
 try{
  const renderer=new THREE.WebGLRenderer({canvas,alpha:true,antialias:true});renderer.setPixelRatio(Math.min(devicePixelRatio,2));
  const scene=new THREE.Scene(),camera=new THREE.PerspectiveCamera(60,1,.1,100);camera.position.z=8;
  const count=180,positions=new Float32Array(count*3);
  for(let i=0;i<count;i++){positions[i*3]=(Math.random()-.5)*17;positions[i*3+1]=(Math.random()-.5)*9;positions[i*3+2]=(Math.random()-.5)*8}
  const geometry=new THREE.BufferGeometry();geometry.setAttribute("position",new THREE.BufferAttribute(positions,3));
  const material=new THREE.PointsMaterial({color:0xb84cff,size:.035,transparent:true,opacity:.8});
  const points=new THREE.Points(geometry,material);scene.add(points);
  function resize(){const w=canvas.clientWidth,h=canvas.clientHeight;renderer.setSize(w,h,false);camera.aspect=w/h;camera.updateProjectionMatrix()}
  window.addEventListener("resize",resize);resize();
  function animate(){requestAnimationFrame(animate);points.rotation.y+=.0005;points.rotation.z+=.00015;renderer.render(scene,camera)}animate();
 }catch(e){console.info("3D particles unavailable",e)}
})();

const audio=document.getElementById("audio-player"),playBtn=document.getElementById("play-track"),progress=document.getElementById("progress");
const featuredTrack={title:"Moxion Deep SA , Sasha Thwalingca & Dj Ntsira SA - Phendula Nkosi (Feat. 021 Production  & Sherman)",category:"FEATURED SINGLE",audioUrl:"assets/audio/phendula-nkosi.mp3",description:"Listen to the latest release from DJ NSTIRA."};
let tracks=[featuredTrack],trackIndex=0;
const trackTitle=document.getElementById("track-title");
audio.src=featuredTrack.audioUrl;
trackTitle.textContent=featuredTrack.title;
trackTitle.title=featuredTrack.title;
const fmt=t=>{if(!Number.isFinite(t))return "0:00";return `${Math.floor(t/60)}:${String(Math.floor(t%60)).padStart(2,"0")}`};
function setTrack(i){if(!tracks.length)return;trackIndex=(i+tracks.length)%tracks.length;const t=tracks[trackIndex];audio.src=t.audioUrl;trackTitle.textContent=t.title;trackTitle.title=t.title;audio.play().then(()=>playBtn.textContent="Ⅱ").catch(()=>playBtn.textContent="▶")}
document.getElementById("music-list").addEventListener("click",event=>{if(!(event.target instanceof Element))return;const button=event.target.closest(".play-mix");if(button)setTrack(Number(button.dataset.index))});
playBtn.addEventListener("click",()=>{if(!audio.src){document.getElementById("track-title").textContent="Add audio in the admin dashboard first";return}if(audio.paused){audio.play();playBtn.textContent="Ⅱ"}else{audio.pause();playBtn.textContent="▶"}});
document.getElementById("prev-track").addEventListener("click",()=>setTrack(trackIndex-1));
document.getElementById("next-track").addEventListener("click",()=>setTrack(trackIndex+1));
audio.addEventListener("timeupdate",()=>{progress.value=audio.duration?(audio.currentTime/audio.duration)*100:0;document.getElementById("current-time").textContent=fmt(audio.currentTime);document.getElementById("duration").textContent=fmt(audio.duration)});
progress.addEventListener("input",()=>{if(audio.duration)audio.currentTime=(progress.value/100)*audio.duration});
audio.addEventListener("ended",()=>setTrack(trackIndex+1));
document.getElementById("mute-track").addEventListener("click",()=>{audio.muted=!audio.muted;document.getElementById("mute-track").textContent=audio.muted?"◖×":"◖))"});

async function loadPublicContent(){
 try{
  const [trackRes,eventRes]=await Promise.all([fetch(`${API}/tracks`),fetch(`${API}/events`)]);
  if(trackRes.ok){const serverTracks=await trackRes.json();tracks=[featuredTrack,...serverTracks.filter(t=>t.title!==featuredTrack.title&&t.audioUrl!==featuredTrack.audioUrl)];if(tracks.length){const list=document.getElementById("music-list");list.innerHTML=tracks.map((t,i)=>`<article class="music-card"><div class="cover-art cover-${["one","two","three"][i%3]}"><span>DJ NSTIRA</span><b>MIX ${String(i+1).padStart(2,"0")}</b></div><div class="mix-info"><small>${escapeHtml(t.category||"LATEST MIX")}</small><h3>${escapeHtml(t.title)}</h3><p>${escapeHtml(t.description||"A DJ NSTIRA selection.")}</p><button class="text-button play-mix" data-index="${i}" ${!t.audioUrl?"disabled":""}>${t.audioUrl?"▶ PLAY MIX":"AUDIO COMING SOON"}</button></div></article>`).join("")}}
  if(eventRes.ok){const events=await eventRes.json();if(events.length){document.getElementById("events-list").innerHTML=events.map(e=>{const d=new Date(e.eventDate+"T12:00:00");return `<article class="event-row"><div class="event-date">${d.toLocaleDateString("en-ZA",{day:"2-digit",month:"short"}).toUpperCase()}</div><div><h3>${escapeHtml(e.title)}</h3><p>${escapeHtml(e.venue||"Venue to be announced")} · ${escapeHtml(e.city||"")}</p></div><a href="#booking">BOOK / ENQUIRE ↗</a></article>`}).join("")}}
 }catch(e){console.info("API not connected yet; showing starter content.")}
}
function escapeHtml(v=""){return String(v).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
loadPublicContent();

document.getElementById("booking-form").addEventListener("submit",async e=>{
 e.preventDefault();const form=e.currentTarget,feedback=document.getElementById("booking-feedback"),data=Object.fromEntries(new FormData(form).entries());
 if(new Date(data.eventDate+"T00:00:00")<new Date(new Date().toDateString())){feedback.textContent="Please choose a future event date.";return}
 const button=form.querySelector("button[type=submit]");button.disabled=true;button.textContent="SENDING...";
 try{const res=await fetch(`${API}/bookings`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(data)});const body=await res.json().catch(()=>({}));
 if(!res.ok)throw new Error(body.message||"Could not submit your request.");
 feedback.textContent="Booking request received! DJ NSTIRA will be in touch.";feedback.style.color="#9ef0c1";form.reset();
 }catch(err){feedback.textContent=err.message==="Failed to fetch"?"Booking service is offline. Start the Java backend and try again.":err.message;feedback.style.color="#ff9dbb"}
 finally{button.disabled=false;button.innerHTML='SEND BOOKING REQUEST <span>↗</span>'}
});
