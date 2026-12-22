(function(){
"use strict";
function appTheme(){try{return localStorage.getItem("aiveditor.theme")||"dark"}catch(e){return"dark"}}
function applyTheme(t){try{localStorage.setItem("aiveditor.theme",t)}catch(e){}if(t==="light")document.documentElement.setAttribute("data-theme","light");else document.documentElement.removeAttribute("data-theme");var b=document.getElementById("hmThemeBtn");if(b)b.innerHTML=icon(t==="light"?"moon":"sun",18)}
try{if(appTheme()==="light")document.documentElement.setAttribute("data-theme","light")}catch(e){}
var ICONS={home:'<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/>',plus:'<path d="M12 5v14M5 12h14"/>',trash:'<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/><path d="M10 11v6M14 11v6"/>',sliders:'<path d="M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1"/><circle cx="15" cy="6" r="2"/><circle cx="9" cy="12" r="2"/><circle cx="17" cy="18" r="2"/>',search:'<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/>',dots:'<circle cx="5" cy="12" r="1.6" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="1.6" fill="currentColor" stroke="none"/><circle cx="19" cy="12" r="1.6" fill="currentColor" stroke="none"/>',x:'<path d="M18 6 6 18M6 6l12 12"/>',check:'<path d="M20 6 9 17l-5-5"/>',copy:'<rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15V5a2 2 0 0 1 2-2h10"/>',regen:'<path d="M21 12a9 9 0 1 1-2.6-6.4"/><path d="M21 3v6h-6"/>',globe:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a15 15 0 0 1 0 18M12 3a15 15 0 0 0 0 18"/>',image:'<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="9" cy="9" r="2"/><path d="m21 15-5-5L5 21"/>',film:'<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',mic:'<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',file:'<path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z"/><path d="M14 3v6h6"/>',link:'<path d="M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7"/><path d="M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7"/>',send:'<path d="M12 19V5M5 12l7-7 7 7"/>',back:'<path d="M19 12H5M12 19l-7-7 7-7"/>',edit:'<path d="M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5z"/>',chat:'<path d="M21 12a8 8 0 0 1-8 8H4l2-3a8 8 0 1 1 15-5z"/>',play:'<path d="M7 4.5v15l13-7.5z" fill="currentColor" stroke="none"/>',pause:'<path d="M9 5v14M15 5v14"/>',type:'<path d="M4 7V5h16v2M12 5v14M9 19h6"/>',split:'<circle cx="6" cy="6" r="2.5"/><circle cx="6" cy="18" r="2.5"/><path d="M20 4 8.2 15.8M20 20 8.2 8.2"/>',download:'<path d="M12 3v12M7 10l5 5 5-5M4 21h16"/>',undo:'<path d="M9 14 4 9l5-5"/><path d="M4 9h10a6 6 0 0 1 0 12h-3"/>',redo:'<path d="m15 14 5-5-5-5"/><path d="M20 9H10a6 6 0 0 0 0 12h3"/>',duplicate:'<rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15V6a2 2 0 0 1 2-2h9"/>',upload:'<path d="M12 15V3M7 8l5-5 5 5M4 21h16"/>',volume:'<path d="M11 5 6 9H3v6h3l5 4z"/><path d="M15.5 8.5a5 5 0 0 1 0 7"/>',spark:'<path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"/>',clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',folder:'<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',filter:'<path d="M4 5h16l-6 7v6l-4 2v-8z"/>',info:'<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',chev:'<path d="m6 9 6 6 6-6"/>'};
ICONS.bell='<path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>';
ICONS.user='<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>';
ICONS.sun='<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>';ICONS.moon='<path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/>';
ICONS.music='<path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>';
ICONS.script='<path d="M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8l-4 2V5a2 2 0 0 1 2-2z"/><path d="M9 8h6M9 12h6M9 16h4"/>';
ICONS.layers='<rect x="3" y="3" width="12" height="12" rx="2"/><path d="M9 9h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H11a2 2 0 0 1-2-2z"/>';
ICONS.captions='<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 13h4M13 13h4M7 10h2M11 10h6"/>';
ICONS.rings='<circle cx="12" cy="8" r="4"/><circle cx="8.5" cy="15" r="4"/><circle cx="15.5" cy="15" r="4"/>';
ICONS.chevLeft='<path d="m15 18-6-6 6-6"/>';
ICONS.eye='<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>';
ICONS.eyeOff='<path d="M9.9 4.2A10.7 10.7 0 0 1 12 4c6.5 0 10 8 10 8a18.5 18.5 0 0 1-2.5 3.6"/><path d="M6.6 6.6A18.3 18.3 0 0 0 2 12s3.5 8 10 8a10.4 10.4 0 0 0 5.4-1.6"/><path d="m2 2 20 20"/>';
ICONS.zoomIn='<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3M11 8v6M8 11h6"/>';
ICONS.zoomOut='<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3M8 11h6"/>';
ICONS.gauge='<path d="m12 14 4-4"/><path d="M3.3 19A10 10 0 1 1 20.7 19"/>';
ICONS.move='<path d="M5 9l-3 3 3 3M9 5l3-3 3 3M15 19l-3 3-3-3M19 9l3 3-3 3M2 12h20M12 2v20"/>';
ICONS.lock='<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>';
ICONS.unlock='<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 7.4-2"/>';
ICONS.volumeOff='<path d="M11 5 6 9H3v6h3l5 4z"/><path d="m22 9-6 6M16 9l6 6"/>';
ICONS.anim='<circle cx="12" cy="12" r="3.5"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2"/>';
ICONS.crop='<path d="M6 2v14a2 2 0 0 0 2 2h14"/><path d="M2 6h14a2 2 0 0 1 2 2v14"/>';
ICONS.replace='<path d="M17 3l4 4-4 4"/><path d="M21 7H9a5 5 0 0 0-5 5"/><path d="M7 21l-4-4 4-4"/><path d="M3 17h12a5 5 0 0 0 5-5"/>';
ICONS.reverse='<path d="M3 12a9 9 0 1 0 2.6-6.4"/><path d="M3 4v5h5"/>';
ICONS.freeze='<path d="M12 2v20M4 6l16 12M20 6L4 18"/>';
ICONS.mask='<path d="M4 4h16v11a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z"/><circle cx="9" cy="10" r="1.2" fill="currentColor" stroke="none"/><circle cx="15" cy="10" r="1.2" fill="currentColor" stroke="none"/><path d="M9 15c1 1.2 5 1.2 6 0"/>';
ICONS.quality='<path d="M12 2l2.9 6.3 6.9.8-5.1 4.7 1.4 6.8-6.1-3.4-6.1 3.4 1.4-6.8L2.2 9.1l6.9-.8z"/>';
applyTheme(appTheme());
function icon(n,s){s=s||18;return '<svg class="ic" width="'+s+'" height="'+s+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'+(ICONS[n]||"")+'</svg>'}
function paintIcons(root){(root||document).querySelectorAll("[data-icon]").forEach(function(el){if(el.dataset.done)return;el.dataset.done="1";el.innerHTML=icon(el.getAttribute("data-icon"),18)})}
var MAX_MEDIA_BYTES=1024*1024*1024;
function fmtBytes(n){n=+n||0;if(n<1024)return n+" B";if(n<1048576)return(n/1024).toFixed(1)+" KB";if(n<1073741824)return(n/1048576).toFixed(1)+" MB";return(n/1073741824).toFixed(2)+" GB"}
var MEDIA_URLS=Object.create(null);
var MEM_BLOBS=Object.create(null);
var MediaDB=(function(){
  var dbp=null;
  function open(){
    if(dbp)return dbp;
    dbp=new Promise(function(resolve){
      try{
        if(!window.indexedDB){resolve(null);return}
        var req=indexedDB.open("aiveditor.media.v1",1);
        req.onupgradeneeded=function(){try{var db=req.result;if(!db.objectStoreNames.contains("blobs"))db.createObjectStore("blobs")}catch(e){}};
        req.onsuccess=function(){resolve(req.result)};
        req.onerror=function(){resolve(null)};
      }catch(e){resolve(null)}
    });
    return dbp;
  }
  return{
    put:async function(id,blob){
      if(!id||!blob)return false;
      var ok=await this.putLocal(id,blob);
      try{if(typeof Cloud!=="undefined"&&Cloud)Cloud.queueMedia(id)}catch(e){}
      return ok;
    },
    get:async function(id){
      if(!id)return null;
      if(MEM_BLOBS[id])return MEM_BLOBS[id];
      var db=await open();if(!db){
        try{if(typeof Cloud!=="undefined"&&Cloud&&Cloud.mediaFetch){var cb0=await Cloud.mediaFetch(id);if(cb0)return cb0}}catch(e){}
        return null;
      }
      return await new Promise(function(resolve){
        try{
          var tx=db.transaction("blobs","readonly");
          var r=tx.objectStore("blobs").get(id);
          r.onsuccess=function(){
            var b=r.result||null;
            if(b){resolve(b);return}
            try{
              if(typeof Cloud!=="undefined"&&Cloud&&Cloud.mediaFetch){Cloud.mediaFetch(id).then(function(cb){resolve(cb||null)}).catch(function(){resolve(null)})}
              else resolve(null);
            }catch(e){resolve(null)}
          };
          r.onerror=function(){resolve(null)};
        }catch(e){resolve(null)}
      });
    },
    del:async function(id){
      if(!id)return;
      delete MEM_BLOBS[id];
      if(MEDIA_URLS[id]){try{URL.revokeObjectURL(MEDIA_URLS[id])}catch(e){}delete MEDIA_URLS[id]}
      var db=await open();if(!db)return;
      await new Promise(function(resolve){
        try{
          var tx=db.transaction("blobs","readwrite");
          tx.objectStore("blobs").delete(id);
          tx.oncomplete=function(){resolve()};
          tx.onerror=function(){resolve()};
        }catch(e){resolve()}
      });
    },
    urlFor:async function(id){
      if(!id)return "";
      if(MEDIA_URLS[id])return MEDIA_URLS[id];
      var blob=await this.get(id);
      if(!blob)return "";
      try{MEDIA_URLS[id]=URL.createObjectURL(blob);return MEDIA_URLS[id]}catch(e){return""}
    },
    dataUrlFor:async function(id,maxBytes){
      var blob=await this.get(id);
      if(!blob)return "";
      if(maxBytes&&blob.size>maxBytes)return "";
      return await new Promise(function(resolve){
        try{
          var r=new FileReader();
          r.onload=function(){resolve(typeof r.result==="string"?r.result:"")};
          r.onerror=function(){resolve("")};
          r.readAsDataURL(blob);
        }catch(e){resolve("")}
      });
    },
    putLocal:async function(id,blob){
      if(!id||!blob)return false;
      MEM_BLOBS[id]=blob;
      if(!MEDIA_URLS[id]){try{MEDIA_URLS[id]=URL.createObjectURL(blob)}catch(e){}}
      var db=await open();if(!db)return false;
      return await new Promise(function(resolve){
        try{
          var tx=db.transaction("blobs","readwrite");
          tx.objectStore("blobs").put(blob,id);
          tx.oncomplete=function(){resolve(true)};
          tx.onerror=function(){resolve(false)};
        }catch(e){resolve(false)}
      });
    }
  };
})();
/* Firebase Cloud Sync — survives Gemini Canvas refresh (Canvas wipes localStorage/IndexedDB,
   so without this every reload loses all projects). Config is baked in; nothing to paste.
   projects JSON syncs to Firestore and media blobs to Storage under your email+password login.
   Everything stays local-first when signed out. */
var Cloud=(function(){
  var CFG_KEY="aiveditor.firebase_config";
  var OFF_KEY="aiveditor.firebase_off";
  var EMAIL_KEY="aiveditor.firebase_email";
  var DEFAULT_CFG={apiKey:"AIzaSyBV9l-V0HNXmbh28X1pu-fyMk5rYk8GHzw",authDomain:"video-gen-ai-app.firebaseapp.com",projectId:"video-gen-ai-app",storageBucket:"video-gen-ai-app.firebasestorage.app",messagingSenderId:"381697023826",appId:"1:381697023826:web:69e46458f40acd5b81e48b",measurementId:"G-LL6NNMVJSG"};
  var SYNCED_KEY="aiveditor.cloud_media";
  var VER="10.12.2";
  var GB="https://www.gstatic.com/firebasejs/"+VER+"/";
  var sdkPromise=null,app=null,db=null,storage=null,authUid="",status="off";
  var syncTimer=null,mediaQueue=[],mediaBusy=0;
  function lsGet(k){try{return localStorage.getItem(k)}catch(e){return null}}
  function lsSet(k,v){try{localStorage.setItem(k,v)}catch(e){}}
  function getCfg(){try{if(lsGet(OFF_KEY)==="1")return null;var raw=lsGet(CFG_KEY);if(raw){var c=JSON.parse(raw);if(c&&c.projectId&&c.apiKey)return c}return DEFAULT_CFG}catch(e){try{return DEFAULT_CFG}catch(e2){return null}}}
  function syncedMap(){try{return JSON.parse(lsGet(SYNCED_KEY)||"{}")}catch(e){return{}}}
  function markSynced(id){try{var m=syncedMap();m[id]=1;lsSet(SYNCED_KEY,JSON.stringify(m))}catch(e){}}
  function isSynced(id){try{if(syncedMap()[id])return true}catch(e){}try{var ps=(typeof DB!=="undefined"&&DB&&DB.projects)||[];for(var i=0;i<ps.length;i++){var md=(ps[i]&&ps[i].media)||[];for(var j=0;j<md.length;j++){if(md[j]&&md[j].id===id&&md[j].cloud)return true}}}catch(e2){}return false}
  function setStatus(s,m){
    status=s;
    try{if(typeof paintProfileBtn==="function")paintProfileBtn()}catch(e){}
    try{if(typeof renderProfilePage==="function"&&typeof appPage!=="undefined"&&appPage==="profile"){var ae=document.activeElement;if(!ae||(ae.tagName!=="INPUT"&&ae.tagName!=="TEXTAREA"))renderProfilePage()}}catch(e){}
    try{
      var el=document.getElementById("cloudStatusEl");
      if(el){el.className="apiBadge "+(s==="ready"?"ok":s==="busy"?"checking":"bad");el.innerHTML='<span class="dot"></span><span><b>'+esc(String(m||s))+"</b></span>"}
    }catch(e){}
  }
  function loadScript(url){
    return new Promise(function(res,rej){
      try{
        if(document.querySelector('script[data-cloud-sdk="'+url+'"]')){res();return}
        var sc=document.createElement("script");sc.src=url;sc.async=true;sc.setAttribute("data-cloud-sdk",url);
        sc.onload=function(){res()};sc.onerror=function(){rej(new Error("Could not load "+url))};
        document.head.appendChild(sc);
      }catch(e){rej(e)}
    });
  }
  function ensureSdk(){
    if(sdkPromise)return sdkPromise;
    sdkPromise=(async function(){
      if(window.firebase&&firebase.apps&&firebase.apps.length)return true;
      var files=["firebase-app-compat.js","firebase-auth-compat.js","firebase-firestore-compat.js","firebase-storage-compat.js"];
      for(var i=0;i<files.length;i++){await loadScript(GB+files[i])}
      if(!(window.firebase&&firebase.initializeApp))throw new Error("Firebase SDK blocked by browser/Canvas");
      return true;
    })();
    return sdkPromise;
  }
  async function connect(opts){
    opts=opts||{};
    var cfg=getCfg();
    if(!cfg){setStatus("off","Cloud sync off — save Firebase config to enable");return false}
    setStatus("busy","Connecting to Firebase…");
    try{
      await ensureSdk();
      if(!firebase.apps.length)firebase.initializeApp(cfg);
      app=firebase.app();
      var auth=firebase.auth();
      var user=auth.currentUser||null;
      if(!user){setStatus("busy","Sign in from your profile to enable cloud sync");try{var ce2=document.getElementById("cloudUidEl");if(ce2)ce2.textContent="(sign-in required)"}catch(e){}return false}
      authUid=(user&&user.uid)||"";
      if(!authUid)throw new Error("No auth uid");
      db=firebase.firestore();storage=firebase.storage();
      setStatus("ready","Cloud connected ("+authUid.slice(0,8)+"…) — auto-sync on");
      try{var ce=document.getElementById("cloudUidEl");if(ce)ce.textContent=authUid}catch(e){}
      return true;
    }catch(e){
      app=null;db=null;storage=null;authUid="";
      setStatus("bad","Cloud error: "+String(e&&e.message?e.message:e).slice(0,140));
      if(opts.notify!==false)toast("Cloud connect failed: "+String(e&&e.message?e.message:e).slice(0,120));
      return false;
    }
  }
  async function signInWithPassword(email,password){
    email=String(email||"").trim();password=String(password||"");
    if(!email||email.indexOf("@")<0){toast("Enter a valid email first");return false}
    if(!password||password.length<6){toast("Password needs 6+ characters");return false}
    var cfg=getCfg();
    if(!cfg){toast("Save your Firebase config first");return false}
    setStatus("busy","Signing in…");
    try{
      await ensureSdk();
      if(!firebase.apps.length)firebase.initializeApp(cfg);
      var auth=firebase.auth();
      lsSet(EMAIL_KEY,email);
      var cred=null,created=false;
      try{cred=await auth.signInWithEmailAndPassword(email,password)}
      catch(se){
        var code=(se&&se.code)||"";
        if(code==="auth/user-not-found"||code==="auth/invalid-credential"){
          try{cred=await auth.createUserWithEmailAndPassword(email,password);created=true}
          catch(ce2){
            if((ce2&&ce2.code)==="auth/email-already-in-use")throw new Error("Wrong password for this email — try again");
            throw ce2;
          }
        }else if(code==="auth/wrong-password"){throw new Error("Wrong password for this email — try again")}
        else throw se;
      }
      var user=(cred&&cred.user)||auth.currentUser||null;
      if(!user||!user.uid)throw new Error("Sign-in failed");
      authUid=user.uid;
      db=firebase.firestore();storage=firebase.storage();
      setStatus("ready","Cloud connected ("+authUid.slice(0,8)+"…) — auto-sync on");
      try{var ce=document.getElementById("cloudUidEl");if(ce)ce.textContent=authUid}catch(e){}
      try{if(typeof save==="function")save()}catch(e){}
      toast(created?"Account created — signed in":"Signed in — cloud sync on");
      return true;
    }catch(e){
      setStatus("bad","Sign-in failed: "+String(e&&e.message?e.message:e).slice(0,120));
      toast("Sign-in failed: "+String(e&&e.message?e.message:e).slice(0,140));
      return false;
    }
  }
  async function signOutCloud(){
    try{await ensureSdk();if(window.firebase&&firebase.apps&&firebase.apps.length){try{await firebase.auth().signOut()}catch(e){}}}catch(e){}
    authUid="";db=null;storage=null;
    setStatus("off","Signed out — sign in from your profile to sync");
    return true;
  }
  async function sendPasswordReset(email){
    email=String(email||"").trim();
    if(!email||email.indexOf("@")<0){toast("Enter a valid email first");return false}
    var cfg=getCfg();
    if(!cfg){toast("Cloud is not configured in this browser");return false}
    try{
      await ensureSdk();
      if(!firebase.apps.length)firebase.initializeApp(cfg);
      await firebase.auth().sendPasswordResetEmail(email);
      lsSet(EMAIL_KEY,email);
      toast("Reset link sent — check your inbox");
      return true;
    }catch(e){
      var code=(e&&e.code)||"";
      var msg=String((e&&e.message)||e);
      if(code==="auth/user-not-found")msg="No account uses that email — check the address, or just sign in to create it";
      toast("Couldn't send reset link: "+msg.slice(0,140));
      return false;
    }
  }
  function mainRef(){return db.collection("videostudio").doc(authUid)}
  function chunkRef(i){return db.collection("videostudio").doc(authUid).collection("chunks").doc("c"+i)}
  function localNewest(){
    try{var ps=(typeof DB!=="undefined"&&DB&&DB.projects)||[];var m=0;for(var i=0;i<ps.length;i++){if(ps[i]&&+ps[i].updated>m)m=+ps[i].updated}return m}catch(e){return 0}
  }
  function sanitizeAdopted(r){
    if(!r||!Array.isArray(r.projects))throw new Error("Cloud data has no projects");
    var d=(typeof defaultGlobal==="function")?defaultGlobal():{model:"default"};
    r.global=Object.assign({},d,r.global||{});
    if(!Array.isArray(r.clonedVoices))r.clonedVoices=[];
    if(!Array.isArray(r.folders))r.folders=["General"];
    r.projects.forEach(function(p){
      (p.media||[]).forEach(function(m){if(m&&m.dataUrl&&String(m.dataUrl).indexOf("blob:")===0)m.dataUrl=""});
      ((p.editor&&p.editor.clips)||[]).forEach(function(c){if(c&&c.src&&String(c.src).indexOf("blob:")===0)c.src=""});
    });
    return r;
  }
  async function pumpMedia(){
    if(mediaBusy>=2)return;
    var id=mediaQueue.shift();
    if(!id)return;
    mediaBusy++;
    try{await uploadMedia(id)}catch(e){}
    mediaBusy--;
    pumpMedia();
  }
  async function pushAll(){
    if(!db||!authUid)return false;
    var str="";
    try{str=JSON.stringify((typeof DB!=="undefined")?DB:{projects:[]})}catch(e){throw new Error("Could not serialize projects")}
    setStatus("busy","Syncing to cloud…");
    try{
      var CH=700000,n=Math.ceil(str.length/CH);
      if(n<=1){
        await mainRef().set({updated:now(),chunks:0,json:str});
        try{var old=await db.collection("videostudio").doc(authUid).collection("chunks").get();var bd=db.batch(),c0=0;old.forEach(function(d){bd.delete(d.ref);c0++});if(c0)await bd.commit()}catch(e){}
      }else{
        await mainRef().set({updated:now(),chunks:n,json:""});
        for(var i=0;i<n;i++){await chunkRef(i).set({i:i,n:n,part:str.slice(i*CH,(i+1)*CH)})}
      }
      setStatus("ready","Cloud connected ("+authUid.slice(0,8)+"…) — synced just now");
      await sweepMedia();
      return true;
    }catch(e){
      setStatus("bad","Cloud push failed: "+String(e&&e.message?e.message:e).slice(0,120));
      return false;
    }
  }
  async function sweepMedia(){
    if(!storage||!authUid)return;
    try{
      var ids=[];
      var ps=(typeof DB!=="undefined"&&DB&&DB.projects)||[];
      ps.forEach(function(p){((p&&p.media)||[]).forEach(function(m){if(m&&m.id&&!isSynced(m.id))ids.push(m.id)})});
      ids=ids.slice(0,40);
      for(var i=0;i<ids.length;i++){await uploadMedia(ids[i])}
    }catch(e){}
  }
  async function uploadMedia(id){
    if(!storage||!authUid||!id||isSynced(id))return false;
    try{
      var blob=await MediaDB.get(id);
      if(!blob||!blob.size)return false;
      var ref=storage.ref("vs/"+authUid+"/"+id);
      await ref.put(blob,{contentType:blob.type||"application/octet-stream"});
      markSynced(id);
      try{
        var ps=(typeof DB!=="undefined"&&DB&&DB.projects)||[],chg=false;
        ps.forEach(function(p){((p&&p.media)||[]).forEach(function(m){if(m&&m.id===id&&!m.cloud){m.cloud=1;chg=true}})});
        if(chg&&typeof save==="function")save();
      }catch(e){}
      return true;
    }catch(e){return false}
  }
  async function mediaFetch(id){
    if(!id||!storage||!authUid||!isSynced(id))return null;
    try{
      var url=await storage.ref("vs/"+authUid+"/"+id).getDownloadURL();
      var r=await fetch(url);
      if(!r.ok)return null;
      var blob=await r.blob();
      if(!blob||!blob.size)return null;
      await MediaDB.putLocal(id,blob);
      return blob;
    }catch(e){return null}
  }
  function scheduleSync(){
    try{
      if(!getCfg())return;
      if(syncTimer)clearTimeout(syncTimer);
      syncTimer=setTimeout(function(){syncTimer=null;if(db&&authUid)pushAll();},3000);
    }catch(e){}
  }
  async function boot(){
    var cfg=getCfg();
    if(!cfg){setStatus("off","Cloud sync off — save Firebase config to enable");return}
    var hadLocal=false;
    try{hadLocal=!!lsGet("aiveditor.v1")}catch(e){}
    var ok=await connect({notify:false});
    if(!ok||!db)return;
    try{
      var snap=await mainRef().get();
      if(!snap.exists){setStatus("ready","Cloud connected — nothing stored yet, will push");scheduleSync();return}
      var meta=snap.data()||{};
      var str=meta.json||"";
      if(meta.chunks>0){
        var parts=[];
        for(var i=0;i<meta.chunks;i++){var cs=await chunkRef(i).get();if(!cs.exists)throw new Error("Cloud chunk "+i+" missing");parts.push(cs.data().part||"")}
        str=parts.join("");
      }
      if(!str){setStatus("ready","Cloud connected — empty record");return}
      var cloudDB=sanitizeAdopted(JSON.parse(str));
      var cloudNewest=0;
      cloudDB.projects.forEach(function(p){if(p&&+p.updated>cloudNewest)cloudNewest=+p.updated});
      var nLocal=((typeof DB!=="undefined"&&DB&&DB.projects)||[]).filter(function(p){return p&&(p.name!=="Launch trailer"||(p.media&&p.media.length)||(p.messages&&p.messages.length))}).length;
      var localNew=(hadLocal||nLocal>0)?localNewest():0;
      if(!hadLocal&&nLocal===0){
        DB=cloudDB;if(typeof save==="function")save();
        try{if(window.__app)window.__app.DB=DB}catch(e){}
        setStatus("ready","Cloud connected — restored "+cloudDB.projects.length+" project(s)");
        toast("Restored "+cloudDB.projects.length+" project(s) from cloud");
        rerenderAll();
      }else if(cloudNewest>localNew+5000){
        var keep=await askConfirm("Cloud has newer data","Cloud copy is newer than this browser. Load the cloud version? (Cancel keeps local and pushes it up.)","Load cloud");
        if(keep){
          DB=cloudDB;if(typeof save==="function")save();
          try{if(window.__app)window.__app.DB=DB}catch(e){}
          toast("Loaded newer cloud data");
          rerenderAll();
        }else{pushAll()}
        setStatus("ready","Cloud connected ("+authUid.slice(0,8)+"…) — auto-sync on");
      }else{
        if(localNew>=cloudNewest)scheduleSync();
        setStatus("ready","Cloud connected ("+authUid.slice(0,8)+"…) — auto-sync on");
      }
    }catch(e){
      setStatus("bad","Cloud restore failed: "+String(e&&e.message?e.message:e).slice(0,120));
    }
  }
  function rerenderAll(){
    try{
      if(typeof renderProjects==="function")renderProjects();
      if(typeof activeId!=="undefined"&&activeId&&(typeof active==="function")&&active()){
        try{openProject(activeId)}catch(e){if(typeof showAppPage==="function")showAppPage("home")}
      }else if(typeof showAppPage==="function")showAppPage("home");
      if(typeof renderAIPage==="function"){try{renderAIPage()}catch(e){}}
    }catch(e){}
  }
  return{
    boot:boot,connect:connect,scheduleSync:scheduleSync,
    queueMedia:function(id){try{if(!getCfg())return;if(mediaQueue.indexOf(id)<0)mediaQueue.push(id);pumpMedia()}catch(e){}},
    mediaFetch:mediaFetch,
    signIn:signInWithPassword,
    signOut:signOutCloud,
    sendReset:sendPasswordReset,
    getEffectiveConfig:function(){var c=getCfg();return c?JSON.stringify(c):""},
    syncNow:async function(){var ok=await connect({notify:true});if(ok)await pushAll();},
    saveConfig:function(s){s=String(s||"");if(s){try{localStorage.removeItem(OFF_KEY)}catch(e){}lsSet(CFG_KEY,s)}else{lsSet(CFG_KEY,"");lsSet(OFF_KEY,"1");authUid="";db=null;storage=null;setStatus("off","Cloud sync off — save Firebase config to enable")}},
    getConfig:function(){return lsGet(CFG_KEY)||""},
    getUid:function(){return authUid||""},
    getEmail:function(){return lsGet(EMAIL_KEY)||""},
    refreshUI:function(){
      try{
        var ue=document.getElementById("cloudUidEl");if(ue)ue.textContent=authUid||"(not connected)";
        setStatus(status==="off"?"off":status,status==="off"?"Cloud sync off — sign in from your profile":(status==="ready"?"Cloud connected — auto-sync on":status));
      }catch(e){}
    }
  };
})();
function detectMediaKind(file,fallback){
  var t=(file&&file.type?String(file.type):"").toLowerCase();
  if(t.indexOf("image/")===0)return"image";
  if(t.indexOf("video/")===0)return"video";
  if(t.indexOf("audio/")===0)return"audio";
  var nm=(file&&file.name?String(file.name):"").toLowerCase();
  if(/\.(mp4|webm|mov|mkv|m4v|avi|mpg|mpeg|3gp|ts)$/.test(nm))return"video";
  if(/\.(png|jpe?g|gif|webp|bmp|svg|avif|heic)$/.test(nm))return"image";
  if(/\.(mp3|wav|ogg|m4a|aac|flac|opus|wma)$/.test(nm))return"audio";
  return fallback||"document";
}
function guessMime(name,kind){
  var nm=String(name||"").toLowerCase();
  if(/\.mp4$|\.m4v$/.test(nm))return"video/mp4";
  if(/\.webm$/.test(nm))return"video/webm";
  if(/\.mov$/.test(nm))return"video/quicktime";
  if(/\.mkv$/.test(nm))return"video/x-matroska";
  if(/\.mp3$/.test(nm))return"audio/mpeg";
  if(/\.wav$/.test(nm))return"audio/wav";
  if(/\.png$/.test(nm))return"image/png";
  if(/\.jpe?g$/.test(nm))return"image/jpeg";
  if(/\.webp$/.test(nm))return"image/webp";
  return kind==="video"?"video/mp4":kind==="audio"?"audio/mpeg":kind==="image"?"image/png":"application/octet-stream";
}
function mediaSrc(m){
  if(!m)return"";
  if(m.id&&MEDIA_URLS[m.id])return MEDIA_URLS[m.id];
  if(m.dataUrl&&m.dataUrl.indexOf("blob:")!==0)return m.dataUrl;
  if(m.url)return m.url;
  return"";
}
function mediaThumb(m){
  if(!m)return"";
  if(m.thumbUrl)return m.thumbUrl;
  if(m.kind==="image")return mediaSrc(m);
  return"";
}
function clipMedia(c){
  var p=active();if(!p||!c)return null;
  if(c.mediaId){for(var i=0;i<(p.media||[]).length;i++)if(p.media[i].id===c.mediaId)return p.media[i]}
  return null;
}
function clipSrc(c){
  if(!c)return"";
  if(c.mediaId&&MEDIA_URLS[c.mediaId])return MEDIA_URLS[c.mediaId];
  var m=clipMedia(c);
  if(m){var ms=mediaSrc(m);if(ms)return ms}
  if(c.src&&c.src.indexOf("blob:")!==0)return c.src;
  return"";
}
function clipThumb(c){
  if(!c)return"";
  if(c.thumbUrl)return c.thumbUrl;
  var m=clipMedia(c);
  if(m){var mt=mediaThumb(m);if(mt)return mt}
  if(c.kind==="image")return clipSrc(c);
  return"";
}
function clipFrames(c){if(c&&c.frames&&c.frames.length)return c.frames;var m=clipMedia(c);if(m&&m.frames&&m.frames.length)return m.frames;var t2=clipThumb(c);return t2?[t2]:[]}
function unloadMediaEl(el){
  if(!el)return;
  try{el.pause()}catch(e){}
  try{el.removeAttribute("src");el.load()}catch(e){}
}
function drawThumbCanvas(source,sw,sh){
  try{
    var tw=160,th=90;
    var cv=document.createElement("canvas");cv.width=tw;cv.height=th;
    var ctx=cv.getContext("2d");
    ctx.fillStyle="#06080f";ctx.fillRect(0,0,tw,th);
    if(sw>0&&sh>0){
      var sc=Math.max(tw/sw,th/sh),dw=sw*sc,dh=sh*sc;
      ctx.drawImage(source,(tw-dw)/2,(th-dh)/2,dw,dh);
    }else{ctx.drawImage(source,0,0,tw,th)}
    return cv.toDataURL("image/jpeg",0.72);
  }catch(e){return""}
}
function fileToDataUrl(f){return new Promise(function(res,rej){var r=new FileReader();r.onload=function(){res(String(r.result||""))};r.onerror=function(){rej(new Error("Failed to read file"))};r.readAsDataURL(f)})}
function probeMediaMeta(url,kind){
  if(!url)return Promise.resolve({dur:kind==="video"?5:3,thumbUrl:""});
  if(kind==="image"){
    return new Promise(function(resolve){
      var done=false,im=new Image();
      var fin=function(res){if(done)return;done=true;clearTimeout(tm);im.onload=null;im.onerror=null;resolve(res)};
      var tm=setTimeout(function(){fin({dur:3,thumbUrl:""})},5000);
      im.onload=function(){fin({dur:3,w:im.naturalWidth,h:im.naturalHeight,thumbUrl:drawThumbCanvas(im,im.naturalWidth,im.naturalHeight)})};
      im.onerror=function(){fin({dur:3,thumbUrl:""})};
      im.src=url;
    });
  }
  if(kind==="audio"){
    return new Promise(function(resolve){
      var done=false,au=document.createElement("audio");au.preload="metadata";
      var fin=function(res){if(done)return;done=true;clearTimeout(tm);au.onloadedmetadata=null;au.onerror=null;unloadMediaEl(au);resolve(res)};
      var tm=setTimeout(function(){fin({dur:5,thumbUrl:""})},5000);
      au.onloadedmetadata=function(){
        var d=(isFinite(au.duration)&&au.duration>0)?Math.min(3600,Math.max(0.5,Math.round(au.duration*10)/10)):5;
        fin({dur:d,thumbUrl:""});
      };
      au.onerror=function(){fin({dur:5,thumbUrl:"",unsupported:true})};
      au.src=url;
    });
  }
  if(kind==="video"){
    return new Promise(function(resolve){
      var done=false,v=document.createElement("video");
      v.muted=true;v.playsInline=true;v.preload="metadata";
      var dur=5,vw=0,vh=0;
      var fracs=[0.06,0.3,0.55,0.8],fi=0,frames=[];
      var fin=function(res){if(done)return;done=true;clearTimeout(tm);try{v.onloadedmetadata=null;v.onseeked=null;v.onloadeddata=null;v.onerror=null}catch(e){}unloadMediaEl(v);resolve(res)};
      var tm=setTimeout(function(){finish()},12000);
      var finish=function(){var th=frames.length?frames[0]:"";fin({dur:dur,w:vw,h:vh,thumbUrl:th,frames:frames})};
      var step=function(){
        if(fi>=fracs.length){finish();return}
        var tt=Math.min(Math.max(0.05,dur*fracs[fi]),Math.max(0.05,dur-0.05));
        try{v.currentTime=tt}catch(e){fi++;step()}
      };
      v.onloadedmetadata=function(){
        dur=(isFinite(v.duration)&&v.duration>0)?Math.min(3600,Math.max(0.5,Math.round(v.duration*10)/10)):5;
        vw=v.videoWidth||0;vh=v.videoHeight||0;
        fi=0;step();
      };
      v.onseeked=function(){
        if(done||!isFinite(v.duration))return;
        try{frames.push(drawThumbCanvas(v,v.videoWidth||vw,v.videoHeight||vh))}catch(e){}
        fi++;step();
      };
      v.onloadeddata=function(){setTimeout(function(){if(!done&&!frames.length){try{frames.push(drawThumbCanvas(v,v.videoWidth||0,v.videoHeight||0))}catch(e){}finish()}},600)};
      v.onerror=function(){fin({dur:5,thumbUrl:"",unsupported:true})};
      v.src=url;
    });
  }
  return Promise.resolve({dur:3,thumbUrl:""});
}
async function hydrateProjectMedia(p){
  if(!p)return false;
  var changed=false;
  var ids={};
  (p.media||[]).forEach(function(m){if(m&&m.id&&(!m.dataUrl||m.dataUrl.indexOf("blob:")===0)&&!m.url)ids[m.id]=true});
  ((p.editor&&p.editor.clips)||[]).forEach(function(c){if(c&&c.mediaId)ids[c.mediaId]=true});
  var list=Object.keys(ids);
  for(var i=0;i<list.length;i++){
    var mid=list[i];
    if(!MEDIA_URLS[mid]){
      var u=await MediaDB.urlFor(mid);
      if(u)changed=true;
    }
  }
  return changed;
}
function cleanupUnusedMediaBlobs(removedIds){
  if(!removedIds||!removedIds.length)return;
  var used={};
  (DB.projects||[]).forEach(function(pr){
    (pr.media||[]).forEach(function(m){if(m&&m.id)used[m.id]=true});
    ((pr.editor&&pr.editor.clips)||[]).forEach(function(c){if(c&&c.mediaId)used[c.mediaId]=true});
  });
  removedIds.forEach(function(id){if(id&&!used[id])MediaDB.del(id)});
}
function collectProjectMediaIds(p){
  var ids=[];if(!p)return ids;
  (p.media||[]).forEach(function(m){if(m&&m.id)ids.push(m.id)});
  ((p.editor&&p.editor.clips)||[]).forEach(function(c){if(c&&c.mediaId)ids.push(c.mediaId)});
  return ids;
}
var LS="aiveditor.v1";
function uid(){return "id"+Date.now().toString(36)+Math.random().toString(36).slice(2,7)}
function now(){return Date.now()}
function esc(s){return String(s==null?"":s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;")}
function fmtTime(t){var d=new Date(t);var h=d.getHours();var m=("0"+d.getMinutes()).slice(-2);var ap=h>=12?"PM":"AM";h=h%12||12;return h+":"+m+" "+ap}
function toast(m){var t=document.createElement("div");t.className="toast";t.textContent=m;document.getElementById("toastEl").appendChild(t);setTimeout(function(){t.remove()},2600)}
var DEFAULT_TEXT_MODEL="gemini-3-flash-preview";
var DEFAULT_IMAGE_MODEL="gemini-3.1-flash-image";
var DEFAULT_TTS_MODEL="gemini-2.5-flash-preview-tts";
var DEFAULT_VOICE="Kore";
var MODELS=[["default","Default · Gemini 3 Flash Preview (Canvas keyless)"],["gemini-3-flash-preview","Gemini 3 Flash Preview · Default"],["gemini-2.5-flash","Gemini 2.5 Flash · Fast multimodal"],["gemini-4-hydrogen","Gemini 4 Hydrogen · New"],["gemini-4-carbon","Gemini 4 Carbon · Deep reasoning"],["gemini-4-argon","Gemini 4 Argon · Deep reasoning"],["gemini-3.1-flash-lite","Gemini 3.1 Flash Lite · Fast low-latency"],["gemini-flash-latest","Gemini Flash Latest · Fast multimodal"],["gemini-flash-lite-latest","Gemini Flash-Lite Latest · Ultra-fast"]];
var IMAGE_MODELS=[["default","Default · Gemini 3.1 Flash Image (Canvas keyless)"],["gemini-3.1-flash-image","Gemini 3.1 Flash Image · Default"],["gemini-3.1-flash-lite-image","Gemini 3.1 Flash Lite Image (Nano Banana Lite)"],["gemini-nano-banana-2.1","Nano Banana 2.1 (High-Quality 1K–4K)"],["gemini-3-pro-image","Gemini 3 Image (Nano Banana)"]];
var TTS_MODELS=[["default","Default · Gemini 2.5 Flash Preview TTS (Canvas keyless)"],["gemini-2.5-flash-preview-tts","Gemini 2.5 Flash Preview TTS · Default"],["gemini-3.8-flash-tts","Gemini 3.8 Flash TTS (Voice Design)"],["gemini-3.8-flash-lite-tts","Gemini 3.8 Flash Lite TTS"]];
var VOICES=[["default","Default · Kore (Balanced)"],["Kore","Kore · Warm & Balanced"],["Puck","Puck · Bright & Energetic"],["Charon","Charon · Deep & Authoritative"],["Fenrir","Fenrir · Bold & Dramatic"],["Aoede","Aoede · Smooth & Expressive"],["Zephyr","Zephyr · Crisp & Airy"]];
// Canvas reference voice cast (exact, from Gemini Studio OS suite): character -> baseVoice + style.
var VOICE_CHARACTERS=[
 {id:'char_01',name:'Leo (Child - 8 yrs)',baseVoice:'Puck',style:'High-pitched, enthusiastic, energetic child voice'},
 {id:'char_02',name:'Mia (Child - 10 yrs)',baseVoice:'Charon',style:'Cheerful, bright, curious young kid voice'},
 {id:'char_03',name:'Lucas (Teen - 15 yrs)',baseVoice:'Fenrir',style:'Casual teenage boy voice with upbeat cadence'},
 {id:'char_04',name:'Chloe (Teen - 17 yrs)',baseVoice:'Kore',style:'Expressive, friendly teenage girl voice'},
 {id:'char_05',name:'Alex (Young Adult - 22 yrs)',baseVoice:'Zephyr',style:'Modern, upbeat college student voice'},
 {id:'char_06',name:'Sophie (Young Adult - 25 yrs)',baseVoice:'Aoede',style:'Warm, articulate, friendly young professional'},
 {id:'char_07',name:'Marcus (Adult - 32 yrs)',baseVoice:'Orus',style:'Confident, clear, professional male narrator voice'},
 {id:'char_08',name:'Elena (Adult - 35 yrs)',baseVoice:'Leda',style:'Calm, soothing, elegant female narrator voice'},
 {id:'char_09',name:'David (Adult - 42 yrs)',baseVoice:'Callirrhoe',style:'Deep, resonant, authoritative professional voice'},
 {id:'char_10',name:'Rachel (Adult - 45 yrs)',baseVoice:'Autonoe',style:'Empathetic, warm, trustworthy adult voice'},
 {id:'char_11',name:'Arthur (Middle Aged - 55 yrs)',baseVoice:'Enceladus',style:'Gravelly, experienced, wise mentor voice'},
 {id:'char_12',name:'Clara (Middle Aged - 58 yrs)',baseVoice:'Iapetus',style:'Graceful, sophisticated middle-aged storyteller voice'},
 {id:'char_13',name:'Grandpa Joe (Elderly - 72 yrs)',baseVoice:'Umbriel',style:'Warm, grandfatherly, gentle and slow-paced voice'},
 {id:'char_14',name:'Grandma Martha (Elderly - 76 yrs)',baseVoice:'Algieba',style:'Kind, comforting elderly grandmother voice'},
 {id:'char_15',name:'Professor Vance (Scholar - 80 yrs)',baseVoice:'Despina',style:'Distinguished, wise academic scholar voice'},
 {id:'char_16',name:'Zoe (Animated Sprite)',baseVoice:'Erinome',style:'Playful, bouncy cartoon sprite voice'},
 {id:'char_17',name:'Titan (Epic Narrator)',baseVoice:'Algenib',style:'Deep cinematic trailer narrator voice'},
 {id:'char_18',name:'Aria (AI Assistant)',baseVoice:'Rasalgethi',style:'Futuristic, ultra-smooth synthetic AI assistant'},
 {id:'char_19',name:'Sam (Casual Friend)',baseVoice:'Laomedeia',style:'Relaxed, friendly next-door neighbor voice'},
 {id:'char_20',name:'Victor (Noir Detective)',baseVoice:'Achernar',style:'Gritty, low-pitched noir detective voice'}
];
var VOICE_CHARACTER_BASES=["Zephyr","Puck","Charon","Kore","Fenrir","Leda","Orus","Aoede","Callirrhoe","Autonoe","Enceladus","Iapetus","Umbriel","Algieba","Despina","Erinome","Algenib","Rasalgethi","Laomedeia","Achernar","Alnilam","Schedar","Gacrux","Pulcherrima","Achird","Zubenelgenubi","Vindemiatrix","Sadachbia","Sadaltager","Sulafat"];
function voiceCharacterById(id){for(var vi=0;vi<VOICE_CHARACTERS.length;vi++){if(VOICE_CHARACTERS[vi].id===id)return VOICE_CHARACTERS[vi]}return null}
function resolveVoicePick(pick){var ch=voiceCharacterById(pick);if(ch)return{baseVoice:ch.baseVoice,stylePrefix:ch.style};return{baseVoice:pick||DEFAULT_VOICE,stylePrefix:""}}
function formatInlineExpressionsPrompt(rawText,characterStyle){
 var hasTags=/\{([^}]+)\}/.test(rawText||"");
 if(!hasTags)return (characterStyle?characterStyle+": ":"")+rawText;
 var transformed=String(rawText).replace(/\{([^}]+)\}/g,function(m,expr){return"\n[Shift vocal emotion and delivery to: "+expr.trim()+"] "});
 return"Follow this character persona throughout: "+characterStyle+". Whenever an emotional delivery cue appears in brackets like [Shift vocal emotion and delivery to: ...], immediately change your vocal tone, emotion, and pacing to match that cue for all text that follows it until the next cue. Do not read the bracketed cues out loud.\n\nScript:\n"+transformed.trim();
}
var LANGS=["Original (Auto-detect)","English","Spanish","French","Portuguese","German","Italian","Arabic","Hindi","Japanese","Korean","Chinese (Mandarin)","Yoruba","Swahili","Russian","Turkish"];
function cleanModel(m,list,def){if(!m)return def;for(var i=0;i<list.length;i++){var v=Array.isArray(list[i])?list[i][0]:list[i];if(v===m)return m}return def}
function resolveModelVal(v,fallback){return(!v||v==="default")?fallback:v}
function defaultGlobal(){return{model:"default",imageModel:"default",ttsModel:"default",voice:"default",tokens:4096,temp:0.7,confirmManual:false,apiKey:"",system:"You are a seasoned, autonomous human-style video editor and creative director. Work freely and incrementally: plan briefly, act with tools, review the result, continue until done. Narrate short progress notes as you go. Use polls (ask_user_input) when a real choice exists. Watch attached videos, listen to audio, read PDFs/docs, search the web, scrape websites, import & clip YouTube videos (even >30 mins), transcribe/translate into captions, clone or synthesize voices, generate or replace visuals, and directly edit the timeline until it looks great. Never stack a new clip on top of an occupied range on the same layer: reuse a free gap, continue after the last clip on that track, or open a new layer down with add_video_track. End with a clear summary."}}
function load(){try{var r=JSON.parse(localStorage.getItem(LS)||"null");if(r&&r.projects){var d=defaultGlobal();r.global=Object.assign({},d,r.global||{});if(r.global.key&&!r.global.apiKey)r.global.apiKey=r.global.key;delete r.global.key;try{var _bk=localStorage.getItem("aiveditor.gemini_key");if(!r.global.apiKey&&_bk)r.global.apiKey=_bk}catch(_e){}if(r.global.model==="gemini-4-hydrogen")r.global.model="default";if(r.global.imageModel==="gemini-3.1-flash-lite-image")r.global.imageModel="default";if(r.global.ttsModel==="gemini-3.8-flash-tts")r.global.ttsModel="default";r.global.model=cleanModel(r.global.model,MODELS,d.model);r.global.imageModel=cleanModel(r.global.imageModel,IMAGE_MODELS,d.imageModel);r.global.ttsModel=cleanModel(r.global.ttsModel,TTS_MODELS,d.ttsModel);r.global.voice=cleanModel(r.global.voice,VOICES,d.voice);if(!Array.isArray(r.clonedVoices))r.clonedVoices=[];r.projects.forEach(function(p){(p.media||[]).forEach(function(m){if(m&&m.dataUrl&&m.dataUrl.indexOf("blob:")===0)m.dataUrl=""});((p.editor&&p.editor.clips)||[]).forEach(function(c){if(c&&c.src&&c.src.indexOf("blob:")===0)c.src=""});if(p.ai){if(p.ai.key&&!p.ai.apiKey)p.ai.apiKey=p.ai.key;delete p.ai.key;if(p.ai.model==="gemini-4-hydrogen")p.ai.model="default";if(p.ai.imageModel==="gemini-3.1-flash-lite-image")p.ai.imageModel="default";if(p.ai.ttsModel==="gemini-3.8-flash-tts")p.ai.ttsModel="default";if(p.ai.model)p.ai.model=cleanModel(p.ai.model,MODELS,r.global.model);if(p.ai.imageModel)p.ai.imageModel=cleanModel(p.ai.imageModel,IMAGE_MODELS,r.global.imageModel);if(p.ai.ttsModel)p.ai.ttsModel=cleanModel(p.ai.ttsModel,TTS_MODELS,r.global.ttsModel);if(p.ai.voice)p.ai.voice=cleanModel(p.ai.voice,VOICES,r.global.voice)}});return r}}catch(e){}return{projects:[],folders:["General"],clonedVoices:[],lastProjectId:null,filter:"",sort:"recent",showTrash:false,trashQuery:"",global:defaultGlobal()}}
function save(){try{localStorage.setItem(LS,JSON.stringify(DB))}catch(e){}try{if(typeof Cloud!=="undefined"&&Cloud)Cloud.scheduleSync()}catch(_e2){}}
var DB=load();if(!DB.global)DB.global=defaultGlobal();if(!Array.isArray(DB.clonedVoices))DB.clonedVoices=[];
var activeId=null,staging=[],sending=false,appPage="home",trashQuery="",chatW=410;
function getP(id){for(var i=0;i<DB.projects.length;i++)if(DB.projects[i].id===id){var _gp=DB.projects[i];if(!Array.isArray(_gp.scripts))_gp.scripts=[];return _gp}return null}
function active(){return getP(activeId)}
function dataUrlToPart(m){
  if(!m||!m.dataUrl||m.dataUrl.indexOf("data:")!==0)return null;
  var comma=m.dataUrl.indexOf(",");
  if(comma<0)return null;
  var head=m.dataUrl.slice(5,comma);
  var mime=(head.split(";")[0]||m.mime||"application/octet-stream").trim();
  return{inlineData:{mimeType:mime,data:m.dataUrl.slice(comma+1)}};
}
function dataUrlToBlob(du){
  try{
    var comma=du.indexOf(",");if(comma<0)return null;
    var mime=(du.slice(5,comma).split(";")[0]||"application/octet-stream").trim();
    var bin=atob(du.slice(comma+1)),len=bin.length,u8=new Uint8Array(len);
    for(var i=0;i<len;i++)u8[i]=bin.charCodeAt(i);
    return new Blob([u8],{type:mime});
  }catch(e){return null}
}
function extractVideoKeyframes(blob,count){
  return new Promise(function(resolve){
    var url="";try{url=URL.createObjectURL(blob)}catch(e){resolve([]);return}
    var v=document.createElement("video");v.muted=true;v.playsInline=true;v.preload="auto";v.src=url;
    var frames=[],done=false;
    var finish=function(){if(done)return;done=true;try{v.src="";v.load()}catch(e){}try{URL.revokeObjectURL(url)}catch(e){}resolve(frames)};
    var timer=setTimeout(finish,14000);
    v.onerror=function(){clearTimeout(timer);finish()};
    v.onloadedmetadata=function(){
      var dur=isFinite(v.duration)&&v.duration>0?v.duration:10;
      var n=Math.max(3,Math.min(count||8,Math.ceil(dur)));
      var times=[];for(var i=0;i<n;i++)times.push(Math.min(dur-0.05,(dur*(i+0.5))/n));
      var idx=0;
      var grab=function(){
        if(done||idx>=times.length){clearTimeout(timer);finish();return}
        var targetT=times[idx++];
        v.onseeked=function(){
          try{
            var cw=320,ch=Math.max(120,Math.round(cw*(v.videoHeight||180)/(v.videoWidth||320)));
            var cv=document.createElement("canvas");cv.width=cw;cv.height=ch;
            cv.getContext("2d").drawImage(v,0,0,cw,ch);
            var du=cv.toDataURL("image/jpeg",0.7);
            var pt=dataUrlToPart({dataUrl:du,mime:"image/jpeg"});
            if(pt){frames.push({text:"[Video frame at "+targetT.toFixed(1)+"s]"});frames.push(pt)}
          }catch(e){}
          grab();
        };
        try{v.currentTime=targetT}catch(e){grab()}
      };
      grab();
    };
  });
}
var AI={
  settings:function(p){
    var d=defaultGlobal(),g=DB.global||{},s=(p&&p.ai)||{};
    var rawModel=cleanModel(s.model||g.model,MODELS,d.model);
    var rawImage=cleanModel(s.imageModel||g.imageModel,IMAGE_MODELS,d.imageModel);
    var rawTts=cleanModel(s.ttsModel||g.ttsModel,TTS_MODELS,d.ttsModel);
    var rawVoice=cleanModel(s.voice||g.voice,VOICES,d.voice);
    return{
      rawModel:rawModel,
      rawImageModel:rawImage,
      rawTtsModel:rawTts,
      rawVoice:rawVoice,
      model:resolveModelVal(rawModel,DEFAULT_TEXT_MODEL),
      imageModel:resolveModelVal(rawImage,DEFAULT_IMAGE_MODEL),
      ttsModel:resolveModelVal(rawTts,DEFAULT_TTS_MODEL),
      voice:resolveModelVal(rawVoice,DEFAULT_VOICE),
      tokens:s.tokens||g.tokens||d.tokens,
      temp:(s.temp==null?(g.temp==null?d.temp:g.temp):s.temp),
      confirmManual:(s.confirmManual!=null?!!s.confirmManual:!!g.confirmManual),
      system:(s.system!=null&&s.system!=="")?s.system:(g.system||d.system)
    };
  },
  _serverChecked:null,
  async hasServer(){
    if(this._serverChecked!==null)return this._serverChecked;
    try{
      if(!/^https?:$/i.test(window.location.protocol)){this._serverChecked=false;return false}
      var ctrl=typeof AbortController!=="undefined"?new AbortController():null;
      var tm=ctrl?setTimeout(function(){ctrl.abort()},2200):0;
      var r=await fetch("/api/health",{method:"GET",signal:ctrl?ctrl.signal:undefined});
      if(tm)clearTimeout(tm);
      if(r.ok){
        var ct=(r.headers.get("content-type")||"").toLowerCase();
        if(ct.indexOf("application/json")>=0){this._serverChecked=true;return true}
      }
    }catch(e){}
    this._serverChecked=false;
    return false;
  },
  async postJson(url,body){
    var srv=await this.hasServer();
    if(!srv)return await CANVAS_RT.dispatch(url,body||{});
    var res=await fetch(url,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)});
    var raw=await res.text();
    var j=null;try{j=JSON.parse(raw)}catch(e){}
    if(!res.ok){
      var msg=(j&&j.error)?j.error:("HTTP "+res.status+(raw?" · "+raw.slice(0,160):""));
      throw new Error(msg);
    }
    return j||{};
  },
  async getMediaBlob(m){
    if(!m)return null;
    if(m.id){
      var b=await MediaDB.get(m.id);
      if(b)return b;
    }
    if(m.dataUrl&&m.dataUrl.indexOf("data:")===0){
      return dataUrlToBlob(m.dataUrl);
    }
    var u=mediaSrc(m);
    if(u&&(u.indexOf("blob:")===0||u.indexOf("/api/")===0)){
      try{var r=await fetch(u);if(r.ok)return await r.blob()}catch(e){}
    }
    return null;
  },
  async ensureGeminiFileUri(m,onStatus){
    if(!m)return null;
    if(!(await this.hasServer()))return null;
    if(m.geminiFileUri&&(!m.geminiFileExpiresAt||m.geminiFileExpiresAt>Date.now()+60000)){
      return{fileUri:m.geminiFileUri,mimeType:m.geminiMimeType||m.mime||guessMime(m.name,m.kind)};
    }
    var blob=await this.getMediaBlob(m);
    if(!blob)return null;
    var mime=m.mime||blob.type||guessMime(m.name,m.kind);
    if(blob.size>240*1024*1024)return null;
    if(onStatus)onStatus("Uploading "+(m.name||m.kind)+" to Gemini…");
    var res=await fetch("/api/gemini/upload",{
      method:"POST",
      headers:{
        "Content-Type":mime,
        "X-File-Mime":mime,
        "X-File-Name":encodeURIComponent(m.name||"media")
      },
      body:blob
    });
    var raw=await res.text();
    var j=null;try{j=JSON.parse(raw)}catch(e){}
    if(!res.ok){
      throw new Error((j&&j.error)?j.error:("Upload failed (HTTP "+res.status+")"));
    }
    m.geminiFileUri=j.fileUri;
    m.geminiMimeType=j.mimeType||mime;
    m.geminiFileExpiresAt=j.expiresAt||(Date.now()+46*3600*1000);
    // Sync onto matching project media item so cache persists across turns & reloads
    var p=active();
    if(p&&p.media&&m.id){
      p.media.forEach(function(pm){
        if(pm.id===m.id){pm.geminiFileUri=m.geminiFileUri;pm.geminiMimeType=m.geminiMimeType;pm.geminiFileExpiresAt=m.geminiFileExpiresAt}
      });
      save();
    }
    return{fileUri:m.geminiFileUri,mimeType:m.geminiMimeType};
  },
  async buildUserParts(prompt,media,allowMedia,onStatus){
    var parts=[];
    if(prompt)parts.push({text:prompt});
    var list=media||[];
    for(var i=0;i<list.length;i++){
      var m=list[i];
      if(m.kind==="image"||m.kind==="video"||m.kind==="audio"){
        if(allowMedia){
          if(m.kind==="video"||m.kind==="audio"){
            try{
              var up=await this.ensureGeminiFileUri(m,onStatus);
              if(up&&up.fileUri){
                parts.push({text:"[Attached "+m.kind+": "+(m.name||"media")+(m.dur?" ("+m.dur.toFixed(1)+"s)":"")+" · mediaId="+m.id+"]"});
                parts.push({fileData:{fileUri:up.fileUri,mimeType:up.mimeType}});
                continue;
              }
            }catch(e){}
            // Fallback for >240MB videos: sample visual frames so Gemini still watches the video
            if(m.kind==="video"){
              var vb=await this.getMediaBlob(m);
              if(vb){
                if(onStatus)onStatus("Sampling keyframes from "+(m.name||"video")+"…");
                var kfs=await extractVideoKeyframes(vb,8);
                if(kfs.length){
                  parts.push({text:"[Sampled keyframes from large video "+(m.name||"video")+" ("+fmtBytes(m.size||vb.size)+") · mediaId="+m.id+"]"});
                  parts=parts.concat(kfs);
                  continue;
                }
              }
            }
          }
          if(m.dataUrl&&m.dataUrl.length<=16*1024*1024){
            var pt=dataUrlToPart(m);
            if(pt){parts.push(pt);continue}
          }
          if(m.id&&(!m.size||m.size<=14*1024*1024)){
            var du=await MediaDB.dataUrlFor(m.id,14*1024*1024);
            if(du){
              var pt2=dataUrlToPart({dataUrl:du,mime:m.mime});
              if(pt2){parts.push(pt2);continue}
            }
          }
        }
        parts.push({text:"[Attached "+(m.kind||"media")+": "+(m.name||"file")+(m.size?" ("+fmtBytes(m.size)+")":"")+" · mediaId="+(m.id||"")+"]"});
        continue;
      }
      if(m.kind==="document"){
        var isPdf=(m.mime==="application/pdf"||/\.pdf$/i.test(m.name||""));
        if(isPdf&&allowMedia){
          try{
            var upPdf=await this.ensureGeminiFileUri(m,onStatus);
            if(upPdf&&upPdf.fileUri){
              parts.push({text:"[Attached PDF Document: "+(m.name||"document.pdf")+(m.size?" ("+fmtBytes(m.size)+")":"")+"]"});
              parts.push({fileData:{fileUri:upPdf.fileUri,mimeType:"application/pdf"}});
              continue;
            }
          }catch(e){}
          if(m.id&&(!m.size||m.size<=12*1024*1024)){
            var pdfDu=await MediaDB.dataUrlFor(m.id,12*1024*1024);
            if(pdfDu){
              var pdfPt=dataUrlToPart({dataUrl:pdfDu,mime:"application/pdf"});
              if(pdfPt){
                parts.push({text:"[Attached PDF Document: "+(m.name||"document.pdf")+"]"});
                parts.push(pdfPt);
                continue;
              }
            }
          }
        }
        if(m.textPreview){
          parts.push({text:"[Document ("+(m.docFormat||"TEXT")+"): "+(m.name||"file")+"]\n"+String(m.textPreview).slice(0,28000)});
        }else{
          parts.push({text:"[Attached document: "+(m.name||"file")+(m.size?" ("+fmtBytes(m.size)+")":"")+"]"});
        }
      }else if(m.kind==="link"||m.kind==="youtube"){
        var uStr=m.url||m.name||"";
        var yid=m.youtubeId||ytId(uStr);
        if(yid){
          var ytTxt="[YouTube Video: "+(m.title||uStr)+" · URL="+uStr+(m.channel?" · Channel="+m.channel:"")+(m.dur?" · Duration="+fmtMS(m.dur):"")+"]";
          if(m.transcriptText)ytTxt+="\n[YouTube Transcript]\n"+String(m.transcriptText).slice(0,16000);
          else ytTxt+="\n(Gemini can watch this YouTube URL directly via fileUri, or call inspect_youtube / download_youtube if available.)";
          parts.push({text:ytTxt});
          if(allowMedia&&/^https?:\/\//i.test(uStr)){
            parts.push({fileData:{fileUri:uStr,mimeType:"video/*"}});
          }
        }else if(m.scraped){
          var scTxt="[Scraped Website: "+(m.scraped.title||uStr)+" ("+uStr+")]";
          if(m.scraped.description)scTxt+="\nDescription: "+m.scraped.description;
          if(m.scraped.textContent)scTxt+="\nPage Content:\n"+String(m.scraped.textContent).slice(0,12000);
          if(Array.isArray(m.scraped.media)&&m.scraped.media.length){
            scTxt+="\nDiscovered Media URLs:\n"+m.scraped.media.slice(0,15).map(function(x){return"- ["+x.kind+"] "+x.url+(x.alt?" ("+x.alt+")":"")}).join("\n");
          }
          parts.push({text:scTxt});
        }else{
          parts.push({text:"[Referenced URL: "+uStr+" — you can call scrape_website on this URL to read its contents and discover downloadable media.]"});
        }
      }else{
        parts.push({text:"[Attachment: "+(m.kind||"file")+" "+(m.name||"")+"]"});
      }
    }
    if(!parts.length)parts.push({text:"Analyze the project."});
    return parts;
  },
  buildTimelineState:function(p){
    var E=(p&&p.editor)||{clips:[],aspect:"16:9",videoTracks:["V1"]};
    return{
      aspect:E.aspect||"16:9",
      playheadSec:Math.round((edPlay.t||0)*100)/100,
      totalDurSec:edTotal(),
      selectedClipId:E.sel||null,
      videoTracks:E.videoTracks||["V1"],
      clips:(E.clips||[]).map(function(c){
        return{
          id:c.id,name:c.name||c.kind,kind:c.kind,track:c.track||(c.kind==="video"||c.kind==="image"?"V1":undefined),
          mediaId:c.mediaId||undefined,start:+c.start||0,dur:+c.dur||0,mediaOffset:+c.mediaOffset||0,
          speed:+c.speed||1,volume:c.volume==null?100:+c.volume,opacity:c.opacity==null?100:+c.opacity,
          fx:c.fx||"none",x:c.x,y:c.y,scale:c.scale,fadeIn:c.fadeIn||0,fadeOut:c.fadeOut||0,
          text:c.kind==="text"?(c.text||""):undefined
        };
      })
    };
  },
  async startChatJob(opts){
    var p=active(),st=this.settings(p);
    var contents=[];
    var hist=((p&&p.messages)||[]).filter(function(m){return m.done&&!m.error&&(m.text||(m.media&&m.media.length))});
    if(hist.length&&hist[hist.length-1].role==="user"&&(hist[hist.length-1].text===(opts.prompt||"")||(opts.userMessageId&&hist[hist.length-1].id===opts.userMessageId)))hist=hist.slice(0,-1);
    hist=hist.slice(-12);
    for(var hi=0;hi<hist.length;hi++){
      var m=hist[hi];
      var role=m.role==="ai"?"model":"user";
      var pts=role==="user"?await AI.buildUserParts(m.text,m.media,hi>=hist.length-1,opts.onStatus):[{text:m.text||""}];
      if(!contents.length&&role==="model")continue;
      if(contents.length&&contents[contents.length-1].role===role){
        contents[contents.length-1].parts=contents[contents.length-1].parts.concat(pts);
      }else{
        contents.push({role:role,parts:pts});
      }
    }
    var curParts=await this.buildUserParts(opts.prompt,opts.media,true,opts.onStatus);

    // Automatically attach active timeline video/audio so Gemini actually watches & listens to the project!
    var stagedIds={};
    (opts.media||[]).forEach(function(m){if(m&&m.id)stagedIds[m.id]=true});
    var timelineMediaIds=[];
    ((p&&p.editor&&p.editor.clips)||[]).forEach(function(cl){
      if(cl.mediaId&&(cl.kind==="video"||cl.kind==="audio"||cl.kind==="image")&&!stagedIds[cl.mediaId]&&timelineMediaIds.indexOf(cl.mediaId)<0){
        timelineMediaIds.push(cl.mediaId);
      }
    });
    // Ensure up to 2 timeline video/audio media items are uploaded so AI can watch/listen/transcribe/clone them
    var attachedTimeline=0;
    for(var ti=0;ti<timelineMediaIds.length&&attachedTimeline<2;ti++){
      var pm=(p.media||[]).find(function(x){return x.id===timelineMediaIds[ti]});
      if(!pm||(pm.kind!=="video"&&pm.kind!=="audio"))continue;
      try{
        var up=await this.ensureGeminiFileUri(pm,opts.onStatus);
        if(up&&up.fileUri){
          curParts.push({text:"[Active timeline "+pm.kind+": "+(pm.name||pm.kind)+(pm.dur?" ("+pm.dur.toFixed(1)+"s)":"")+" · mediaId="+pm.id+"]"});
          curParts.push({fileData:{fileUri:up.fileUri,mimeType:up.mimeType}});
          attachedTimeline++;
        }
      }catch(e){}
    }

    if(contents.length&&contents[contents.length-1].role==="user"){
      contents[contents.length-1].parts=contents[contents.length-1].parts.concat(curParts);
    }else{
      contents.push({role:"user",parts:curParts});
    }

    var inlineImgBudget=0;
    var mediaCatalog=(p&&p.media||[]).slice(0,24).map(function(pm){
      var entry={
        id:pm.id,name:pm.name||pm.kind,kind:pm.kind,dur:pm.dur,
        mimeType:pm.geminiMimeType||pm.mime,
        fileUri:(pm.geminiFileUri&&(!pm.geminiFileExpiresAt||pm.geminiFileExpiresAt>Date.now()+60000))?pm.geminiFileUri:undefined
      };
      if(pm.kind==="image"&&inlineImgBudget<4){
        var src=pm.dataUrl||pm.thumbUrl||"";
        if(typeof src==="string"&&src.indexOf("data:image/")===0&&src.length<450000){
          var comma=src.indexOf(",");
          if(comma>0){
            var mMatch=src.slice(0,comma).match(/data:([^;]+);base64/i);
            if(mMatch){
              entry.inlineData={mimeType:mMatch[1],data:src.slice(comma+1)};
              inlineImgBudget++;
            }
          }
        }
      }
      return entry;
    });

    return await this.postJson("/api/gemini/jobs",{
      projectId:p?p.id:"",
      messageId:opts.messageId||"",
      model:st.model,
      imageModel:st.imageModel,
      ttsModel:st.ttsModel,
      voice:st.voice,
      contents:contents,
      systemInstruction:st.system,
      maxOutputTokens:+st.tokens||4096,
      temperature:st.temp,
      webSearch:!!opts.webSearch,
      confirmManual:!!st.confirmManual,
      timelineState:this.buildTimelineState(p),
      mediaCatalog:mediaCatalog,
      scriptsCatalog:(p&&p.scripts||[]).slice(0,24).map(function(s){return{id:s.id,title:s.title,kind:s.kind,updated:s.updated,preview:String(s.body||"").slice(0,300)}}),
      clonedVoices:DB.clonedVoices||[]
    });
  },
  async confirmJob(jobId,batchId,approved){
    if(!jobId)return{ok:false};
    return await this.postJson("/api/gemini/jobs/"+encodeURIComponent(jobId)+"/confirm",{batchId:batchId,approved:!!approved});
  },
  async respondJob(jobId,promptId,answers,skipped){
    if(!jobId)return{ok:false};
    return await this.postJson("/api/gemini/jobs/"+encodeURIComponent(jobId)+"/respond",{promptId:promptId,answers:answers||{},skipped:!!skipped});
  },
  async runClipper(payload){
    return await this.postJson("/api/gemini/clipper",payload||{});
  },
  async cancelJob(jobId){
    if(!jobId)return;
    try{await this.postJson("/api/gemini/jobs/"+encodeURIComponent(jobId)+"/cancel",{})}catch(e){}
  },
  async generateImage(prompt,optRefDataUrl,aspect,opts){
    var p=active(),st=this.settings(p),o=opts||{};
    return await this.postJson("/api/gemini/image",{
      model:o.model||st.imageModel,
      prompt:String(prompt||"Cinematic b-roll frame").trim(),
      refDataUrl:optRefDataUrl||null,
      aspect:aspect||"16:9",
      webSearch:!!o.webSearch
    });
  },
  async imageToPrompt(imageDataUrl,focusNotes,optModel){
    var p=active(),st=this.settings(p);
    return await this.postJson("/api/gemini/image-to-prompt",{
      imageDataUrl:imageDataUrl,
      focusNotes:focusNotes||"",
      model:optModel||st.model
    });
  },
  async refinePrompt(prompt,refDataUrl,config,batchCount,optModel){
    var p=active(),st=this.settings(p);
    return await this.postJson("/api/gemini/refine-prompt",{
      prompt:prompt||"",
      refDataUrl:refDataUrl||null,
      config:config||{},
      batchCount:batchCount||3,
      model:optModel||st.model
    });
  },
  async captionsFromText(text,targetLanguage,totalDur,instruction,optModel){
    var p=active(),st=this.settings(p);
    return await this.postJson("/api/gemini/captions-from-text",{
      text:text||"",
      targetLanguage:targetLanguage||"",
      totalDur:totalDur||undefined,
      instruction:instruction||"",
      model:optModel||st.model
    });
  },
  async speak(text,optVoice,optStyle,optLanguage){
    var p=active(),st=this.settings(p);
    var cleanText=String(text||"").trim();
    if(!cleanText)throw new Error("Enter voiceover script text first.");
    try{saveScript(p,{title:"Voiceover — "+cleanText.slice(0,50),kind:"voiceover",body:cleanText.slice(0,20000),source:{tool:"speak"}})}catch(eSpk){}
    var voicePick=optVoice||st.voice||"Kore";
    var cloned=(DB.clonedVoices||[]).find(function(v){return v.id===voicePick||v.name===voicePick});
    var baseVoice=cloned?cloned.closestBaseVoice:voicePick;
    var style=[cloned?cloned.voicePersonaStyle:"",optStyle||""].filter(Boolean).join(" ");
    var r=await this.postJson("/api/gemini/tts",{
      model:st.ttsModel,
      text:cleanText,
      voice:baseVoice,
      style:style||undefined,
      language:optLanguage||undefined
    });
    if(r&&r.dataUrl){
      try{var au=new Audio(r.dataUrl);au.play().catch(function(){})}catch(e){}
    }
    return r;
  },
  async cloneVoice(media,profileName,speakText,language,onStatus){
    var up=await this.ensureGeminiFileUri(media,onStatus);
    var body={name:profileName||"",speakText:speakText||"",language:language||""};
    if(up&&up.fileUri){body.fileUri=up.fileUri;body.mimeType=up.mimeType}
    else if(media&&media.dataUrl&&media.dataUrl.indexOf("data:")===0){body.dataUrl=media.dataUrl}
    else{throw new Error("Could not read media sample for voice cloning.")}
    return await this.postJson("/api/gemini/voice-clone",body);
  },
  async transcribeMedia(media,targetLanguage,onStatus){
    var up=await this.ensureGeminiFileUri(media,onStatus);
    var body={targetLanguage:targetLanguage||"",totalDur:media&&media.dur?media.dur:undefined};
    if(up&&up.fileUri){body.fileUri=up.fileUri;body.mimeType=up.mimeType}
    else if(media&&media.dataUrl&&media.dataUrl.indexOf("data:")===0){body.dataUrl=media.dataUrl}
    else{throw new Error("Could not read media file for transcription.")}
    var r=await this.postJson("/api/gemini/transcribe",body);
    try{var _p0=active();if(_p0&&r&&Array.isArray(r.segments)&&r.segments.length)saveScript(_p0,{title:"Transcript — "+((media&&media.name)||"media"),kind:"transcription",body:(targetLanguage?("Translation ("+targetLanguage+")\n\n"):"")+segsToScriptBody(r.segments),source:{tool:"transcribeMedia"}})}catch(eT0){}
    return r;
  },
  async generateCaptions(brief,totalDur,language){
    var p=active(),st=this.settings(p);
    var r=await this.postJson("/api/gemini/captions",{
      model:st.model,
      brief:brief,
      totalDur:totalDur,
      language:language||""
    });
    try{if(p&&Array.isArray(r.segments)&&r.segments.length)saveScript(p,{title:"Captions — "+String(brief||"").slice(0,50),kind:"captions",body:(language?("Language: "+language+"\n\n"):"")+segsToScriptBody(r.segments),source:{tool:"generateCaptions"}})}catch(eC0){}
    return r.segments||[];
  }
};
window.AI=AI;
/* Standalone / Gemini Canvas Built-In Runtime (activates automatically when no backend server is present) */
var CANVAS_API_KEY=""; // Injected automatically at runtime in Gemini Canvas
function geminiApiKey(){try{var _p=(typeof active==="function")?active():null;if(_p&&_p.ai&&_p.ai.apiKey)return _p.ai.apiKey;if(typeof DB!=="undefined"&&DB&&DB.global&&DB.global.apiKey)return DB.global.apiKey;var _ls=localStorage.getItem("aiveditor.gemini_key");if(_ls)return _ls}catch(e){}return CANVAS_API_KEY||""}
function setGeminiApiKey(v){v=String(v||"").trim();try{localStorage.setItem("aiveditor.gemini_key",v)}catch(e){}try{if(typeof DB!=="undefined"){if(!DB.global)DB.global=defaultGlobal();DB.global.apiKey=v;if(typeof save==="function")save()}}catch(e2){}return v}
function geminiKeySource(){try{var _p2=(typeof active==="function")?active():null;if(_p2&&_p2.ai&&_p2.ai.apiKey)return"chat-override";if(typeof DB!=="undefined"&&DB&&DB.global&&DB.global.apiKey)return"browser-key"}catch(e){}try{if(localStorage.getItem("aiveditor.gemini_key"))return"browser-key"}catch(e2){}if(CANVAS_API_KEY)return"canvas-injected";return"none"}
var CANVAS_RT=(function(){
  var BASE="https://generativelanguage.googleapis.com/v1beta/models/";
  var localJobs=Object.create(null);

  function modelChain(kind,req){
    var m=String(req||"").trim();
    if(m==="default"||!m)m=(kind==="image")?DEFAULT_IMAGE_MODEL:((kind==="tts")?DEFAULT_TTS_MODEL:DEFAULT_TEXT_MODEL);
    if(kind==="image"){
      var out=[];
      if(m)out.push(m);
      ["gemini-3.1-flash-image","gemini-3.1-flash-lite-image","gemini-2.5-flash-image-preview"].forEach(function(x){if(out.indexOf(x)<0)out.push(x)});
      return out;
    }
    if(kind==="tts"){
      var outT=[];
      if(m)outT.push(m);
      ["gemini-2.5-flash-preview-tts","gemini-3.8-flash-lite-tts","gemini-3.8-flash-tts"].forEach(function(x){if(outT.indexOf(x)<0)outT.push(x)});
      return outT;
    }
    var outTxt=[];
    if(m)outTxt.push(m);
    ["gemini-3-flash-preview","gemini-2.5-flash","gemini-4-hydrogen"].forEach(function(x){if(outTxt.indexOf(x)<0)outTxt.push(x)});
    return outTxt;
  }

  async function fetchRetry(url,opts,retries){
    var maxR=retries||4,delay=900,lastErr=null;
    // Canvas keyless mode sends ?key= empty (Canvas-injected auth). That auth can be
    // momentarily unready and answer 401/403 on an otherwise fine request — so when the
    // request carries NO key, retry auth failures twice with backoff before giving up.
    var keyless=/[?&]key=$/.test(String(url||""));
    var authTries=0;
    for(var i=0;i<maxR;i++){
      try{
        var r=await fetch(url,opts);
        var txt=await r.text();
        var j=null;try{j=JSON.parse(txt)}catch(e){}
        if(r.ok)return j||{};
        var msg=(j&&j.error&&j.error.message)?j.error.message:("HTTP "+r.status+": "+txt.slice(0,180));
        var err=new Error(msg);err.status=r.status;throw err;
      }catch(e){
        var st=e&&e.status;
        if(keyless&&(st===401||st===403)&&authTries<2){authTries++;lastErr=e;}
        else if(st===404||st===400||st===401||st===403)throw e;
        else lastErr=e;
      }
      if(i<maxR-1)await new Promise(function(res){setTimeout(res,delay);delay*=2});
    }
    throw lastErr||new Error("Gemini REST request failed");
  }

  async function callModel(kind,reqModel,payload){
    var chain=modelChain(kind,reqModel);
    var lastErr=null;
    for(var i=0;i<chain.length;i++){
      var mdl=chain[i];
      var ekey=(typeof geminiApiKey==="function")?geminiApiKey():(CANVAS_API_KEY||"");var url=BASE+encodeURIComponent(mdl)+":generateContent?key="+encodeURIComponent(ekey||"");
      try{
        var data=await fetchRetry(url,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(payload)},3);
        return{model:mdl,data:data};
      }catch(e){
        lastErr=e;
        if(e&&e.status===404&&i<chain.length-1)continue;
        throw e;
      }
    }
    throw lastErr||new Error("No compatible Gemini model succeeded");
  }

  function extractText(data){
    var parts=((((data||{}).candidates||[])[0]||{}).content||{}).parts||[];
    return parts.filter(function(p){return p&&typeof p.text==="string"&&!p.thought}).map(function(p){return p.text}).join("");
  }

  function extractJson(txt,fallback){
    var s=String(txt||"").trim().replace(/^```(?:json)?\s*/i,"").replace(/\s*```$/,"");
    try{return JSON.parse(s)}catch(e){}
    var m=s.match(/\{[\s\S]*\}|\[[\s\S]*\]/);
    if(m){try{return JSON.parse(m[0])}catch(e2){}}
    return fallback;
  }

  function pcm16ToWavDataUrl(base64Pcm,sampleRate){
    var sr=sampleRate||24000;
    var bin=atob(base64Pcm);
    var pcmLen=bin.length;
    var buf=new ArrayBuffer(44+pcmLen);
    var view=new DataView(buf);
    function wr(off,s){for(var i=0;i<s.length;i++)view.setUint8(off+i,s.charCodeAt(i))}
    wr(0,"RIFF");view.setUint32(4,36+pcmLen,true);wr(8,"WAVE");wr(12,"fmt ");
    view.setUint32(16,16,true);view.setUint16(20,1,true);view.setUint16(22,1,true);
    view.setUint32(24,sr,true);view.setUint32(28,sr*2,true);view.setUint16(32,2,true);view.setUint16(34,16,true);
    wr(36,"data");view.setUint32(40,pcmLen,true);
    var bytes=new Uint8Array(buf,44);
    for(var i=0;i<pcmLen;i++)bytes[i]=bin.charCodeAt(i);
    var all=new Uint8Array(buf);
    var chunk="",step=0x8000;
    for(var j=0;j<all.length;j+=step)chunk+=String.fromCharCode.apply(null,all.subarray(j,j+step));
    return "data:audio/wav;base64,"+btoa(chunk);
  }

  function formatSrtTime(sec){
    var ms=Math.max(0,Math.round((+sec||0)*1000));
    var h=Math.floor(ms/3600000);ms%=3600000;
    var m=Math.floor(ms/60000);ms%=60000;
    var s=Math.floor(ms/1000);ms%=1000;
    return String(h).padStart(2,"0")+":"+String(m).padStart(2,"0")+":"+String(s).padStart(2,"0")+","+String(ms).padStart(3,"0");
  }

  function buildCaptionFiles(segs){
    var srt="",vtt="WEBVTT\n\n";
    (segs||[]).forEach(function(sg,idx){
      var st=formatSrtTime(sg.start),en=formatSrtTime(sg.end);
      srt+=(idx+1)+"\n"+st+" --> "+en+"\n"+sg.text+"\n\n";
      vtt+=st.replace(",",".")+" --> "+en.replace(",",".")+"\n"+sg.text+"\n\n";
    });
    return{srt:srt.trim(),vtt:vtt.trim()};
  }

  async function inspectYouTubeOembed(url){
    var oUrl="https://www.youtube.com/oembed?url="+encodeURIComponent(url)+"&format=json";
    var r=await sFetch(oUrl);
    if(!r.ok)throw new Error("Could not inspect YouTube video metadata (HTTP "+r.status+").");
    var d=await r.json();
    var vid=ytId(url);
    var out={
      videoId:vid,url:url,title:d.title||"YouTube Video",author:d.author_name||"",channel:d.author_name||"",
      thumbnail:d.thumbnail_url||(vid?"https://i.ytimg.com/vi/"+vid+"/hqdefault.jpg":""),
      duration:60,durationSec:60,transcript:[],transcriptText:""
    };
    if(vid){
      try{
        var pr=await sFetch("https://www.youtube.com/youtubei/v1/player?key="+INNERTUBE_KEY+"&prettyPrint=false",{
          method:"POST",headers:{"Content-Type":"application/json"},
          body:JSON.stringify({context:{client:{hl:"en",gl:"US",clientName:"ANDROID",clientVersion:"20.10.38",androidSdkVersion:30}},videoId:vid})
        });
        if(pr.ok){var pd=await pr.json();var vd=pd.videoDetails||{};var ls=+vd.lengthSeconds||0;if(ls>0){out.duration=ls;out.durationSec=ls}if(vd.title)out.title=vd.title;if(vd.author)out.channel=vd.author}
      }catch(e5){}
    }
    return out;
  }

  function buildClipperPrompt(body){
    var srcs=Array.isArray(body.sources)?body.sources:[];
    var parts=[];
    var desc="You are an expert AI video editor inside AI Clipper Studio. Analyze the user's media sources and produce a high-impact edited sequence as strict JSON.\n"+
      "Config:\n"+
      "- Style Preset: "+(body.stylePreset||body.preset||"Customize")+"\n"+
      "- Target Duration: "+(body.durationPref||body.durationTarget||"Auto")+"\n"+
      "- Edit Style: "+(body.editStyle||"Chronological")+"\n"+
      "- Aspect: "+(body.aspect||"9:16")+"\n"+
      "- Auto Arrange: "+(body.autoArrange!==false)+"\n"+
      "- Enabled Features: "+JSON.stringify(body.features||[])+"\n"+
      "- User Prompt: "+(body.prompt||"Create an engaging highlight edit with dynamic pacing, masks, transitions, effects, and speed ramps.")+"\n"+
      "- Music Track: "+(body.musicName||"None")+(body.musicDuration?" ("+body.musicDuration+"s)":"")+"\n\n"+
      "Sources:\n"+srcs.map(function(s,i){
        return "["+i+"] "+s.name+" ("+s.kind+", duration="+Math.max(1,+s.duration||+s.durationSec||5)+"s"+(s.youtubeUrl?", youtubeUrl="+s.youtubeUrl:"")+")";
      }).join("\n")+"\n\n"+
      "Return ONLY a JSON object with keys:\n"+
      '{"summary":"short edit summary","clips":[{"sourceIndex":0,"title":"Hook","trimStart":0,"trimEnd":3.5,"mask":"none|circle|rectangle|vignette|split|diagonal|filmstrip","transition":"none|fade|dissolve|wipe-left|wipe-right|zoom-in|flash|glitch","fx":"none|cinematic|bw|warm|cool|vivid|vintage|noir|glitch","speed":1,"scale":1,"cropX":0,"cropY":0,"caption":"optional short caption"}]}\n'+
      "Make sure 0 <= trimStart < trimEnd <= source duration. Generate 4 to 10 punchy clips.";
    parts.push({text:desc});
    srcs.forEach(function(s,i){
      if(s.youtubeUrl){
        parts.push({text:"[Source "+i+" YouTube Video: "+s.name+"]"});
        parts.push({fileData:{fileUri:s.youtubeUrl,mimeType:"video/*"}});
      }
      var kf=s.frameDataUrl||(Array.isArray(s.keyframes)&&s.keyframes[0]);
      if(kf&&kf.indexOf("data:")===0){
        var pt=dataUrlToPart({dataUrl:kf});
        if(pt){parts.push({text:"[Source "+i+" Keyframe]"});parts.push(pt)}
      }
    });
    return parts;
  }

  // yt-dlp-style resolver, fully standalone inside index.html (no superFetch plugin):
  // direct fetch first, then public CORS relays (plain fetch), then Piped/Cobalt.
  // Innertube player API (real progressive MP4s with audio, adaptive pair fallback). Never an iframe.
  var INNERTUBE_KEY="AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8";
  var INNERTUBE_CLIENTS=[
    {clientName:"ANDROID",clientVersion:"20.10.38",androidSdkVersion:30},
    {clientName:"ANDROID",clientVersion:"19.09.37",androidSdkVersion:30},
    {clientName:"ANDROID",clientVersion:"18.11.34",androidSdkVersion:30},
    {clientName:"IOS",clientVersion:"20.10.38",deviceModel:"iPhone16,2",osName:"iOS",osVersion:"18.1.0"}
  ];
  var CORS_RELAYS=[
    "https://api.allorigins.win/raw?url=",
    "https://api.codetabs.com/v1/proxy?quest="
  ];
  function fetchWithTimeout(url,opts,ms){
    var ctrl=(typeof AbortController!=="undefined")?new AbortController():null;
    var tm=null;
    if(ctrl){tm=setTimeout(function(){try{ctrl.abort()}catch(e){}},ms||10000)}
    var o=Object.assign({},opts||{});
    if(ctrl)o.signal=ctrl.signal;
    return fetch(url,o).then(function(r){if(tm)clearTimeout(tm);return r},function(e){if(tm)clearTimeout(tm);throw e});
  }
  // Standalone fetch: direct first (works when the server sends CORS headers:
  // DDG instant, Wikipedia, Openverse, HN Algolia, StackExchange, GitHub, Microlink),
  // then GET-only CORS relays as a last resort for plain page reads.
  async function sFetch(url,opts){
    opts=opts||{};
    var lastErr=null;
    try{return await fetchWithTimeout(url,opts,10000)}catch(e){lastErr=e}
    var isGet=!opts.method||String(opts.method).toUpperCase()==="GET";
    for(var i=0;i<CORS_RELAYS.length;i++){
      if(!isGet)continue; // relays are GET-only; POST goes direct or fails
      try{
        var r=await fetchWithTimeout(CORS_RELAYS[i]+encodeURIComponent(url),opts,10000);
        if(r&&r.ok)return r;
        lastErr=new Error("relay HTTP "+(r&&r.status));
      }catch(e){lastErr=e;continue}
    }
    throw lastErr||new Error("Network request failed.");
  }
  async function innertubeResolve(videoId,wantAudio,maxHeight){
    var lastErr=null,botHits=0;
    for(var round=0;round<2;round++){
      for(var i=0;i<INNERTUBE_CLIENTS.length;i++){
        var d=null;
        try{
          var r=await sFetch("https://www.youtube.com/youtubei/v1/player?key="+INNERTUBE_KEY+"&prettyPrint=false",{
            method:"POST",headers:{"Content-Type":"application/json"},
            body:JSON.stringify({context:{client:Object.assign({hl:"en",gl:"US"},INNERTUBE_CLIENTS[i])},videoId:videoId})
          });
          if(!r.ok){lastErr=new Error("HTTP "+r.status);continue}
          d=await r.json();
        }catch(e){lastErr=e;continue}
        if(!d)continue;
        var st=d.playabilityStatus||{};
        if(st.status!=="OK"){
          var reason=String(st.reason||"");
          if(st.status==="LOGIN_REQUIRED"||reason.indexOf("not a bot")>=0)botHits++;
          lastErr=new Error(reason||"Video unavailable");continue;
        }
        if(!d.streamingData){lastErr=new Error("No streams in response");continue}
        var sd=d.streamingData;
        var allProg=(sd.formats||[]).filter(function(f){return f&&f.url});
        var allVid=(sd.adaptiveFormats||[]).filter(function(f){return f&&f.url&&(f.mimeType||"").indexOf("video/")===0});
        var allAud=(sd.adaptiveFormats||[]).filter(function(f){return f&&f.url&&(f.mimeType||"").indexOf("audio/")===0});
        var pickAud=function(){
          var mp4s=allAud.filter(function(f){return(f.mimeType||"").indexOf("audio/mp4")===0});
          var pool=mp4s.length?mp4s:allAud;
          pool.sort(function(a,b){return(+b.bitrate||0)-(+a.bitrate||0)});
          return pool[0]||null;
        };
        if(wantAudio){
          var a=pickAud();
          if(a)return{kind:"audio",url:a.url,mimeType:(a.mimeType||"").split(";")[0]||"audio/mp4",title:(d.videoDetails||{}).title||""};
          lastErr=new Error("No audio stream found");continue;
        }
        var mp4Prog=allProg.filter(function(f){return(f.mimeType||"").indexOf("video/mp4")===0});
        var progPool=mp4Prog.length?mp4Prog:allProg;
        progPool.sort(function(a,b){return(+b.height||+b.width||0)-(+a.height||+a.width||0)});
        var maxH=+maxHeight||720;
        var prog=null;
        for(var k=0;k<progPool.length;k++){if((+progPool[k].height||+progPool[k].width||0)<=maxH+80){prog=progPool[k];break}}
        if(!prog)prog=progPool[progPool.length-1]||null;
        if(prog)return{kind:"video",progressive:true,url:prog.url,height:+prog.height||0,mimeType:(prog.mimeType||"").split(";")[0]||"video/mp4",title:(d.videoDetails||{}).title||""};
        var mp4Vid=allVid.filter(function(f){return(f.mimeType||"").indexOf("video/mp4")===0});
        var vPool=mp4Vid.length?mp4Vid:allVid;
        vPool.sort(function(a,b){return(+b.width||0)-(+a.width||0)});
        var v=null;
        for(var m2=0;m2<vPool.length;m2++){if((+vPool[m2].height||0)<=maxH+80){v=vPool[m2];break}}
        if(!v)v=vPool[0]||null;
        var a2=pickAud();
        if(v&&a2)return{kind:"video",progressive:false,url:v.url,height:+v.height||0,mimeType:(v.mimeType||"").split(";")[0]||"video/mp4",pairUrl:a2.url,pairMimeType:(a2.mimeType||"").split(";")[0]||"audio/mp4",title:(d.videoDetails||{}).title||""};
        lastErr=new Error("No playable stream found");
      }
      if(round===0)await new Promise(function(res){setTimeout(res,1200)});
    }
    if(botHits>0){var be=new Error("YouTube is blocking downloads for this video right now (bot check). Try another video, retry in a minute, or upload the file directly.");be.bot=true;throw be}
    throw lastErr||new Error("Could not reach YouTube streams. Try again in a moment.");
  }

  var PIPED_INSTANCES=[
    "https://pipedapi.kavin.rocks",
    "https://pipedapi.adminforge.de",
    "https://pipedapi.reallyaweso.me",
    "https://pipedapi.leptons.xyz"
  ];
  async function pipedResolve(videoId,wantAudio,maxHeight){
    var maxH=+maxHeight||720,lastErr=null;
    for(var i=0;i<PIPED_INSTANCES.length;i++){
      var d=null;
      try{
        var r=await sFetch(PIPED_INSTANCES[i]+"/streams/"+encodeURIComponent(videoId),{});
        if(!r.ok){lastErr=new Error("Piped HTTP "+r.status);continue}
        d=await r.json();
      }catch(e){lastErr=e;continue}
      if(!d)continue;
      try{
        if(wantAudio){
          var auds=Array.isArray(d.audioStreams)?d.audioStreams:[];
          auds=auds.filter(function(f){return f&&f.url});
          auds.sort(function(a,b){return(+b.bitrate||0)-(+a.bitrate||0)});
          var a=auds[0];
          if(a)return{kind:"audio",url:a.url,mimeType:String(a.mimeType||a.codec||"audio/mp4").split(";")[0]||"audio/mp4",title:d.title||"",via:"piped"};
          lastErr=new Error("No Piped audio stream");continue;
        }
        var vids=Array.isArray(d.videoStreams)?d.videoStreams:[];
        vids=vids.filter(function(f){return f&&f.url&&!f.videoOnly});
        var mp4s=vids.filter(function(f){return(/mp4/i.test(f.mimeType||"")||/mp4/i.test(f.codec||""))});
        var pool=mp4s.length?mp4s:vids;
        pool.sort(function(a,b){return((+b.height||+b.width||0)-(+a.height||+a.width||0))});
        var pick=null;
        for(var k=0;k<pool.length;k++){if((+pool[k].height||+pool[k].width||0)<=maxH+80){pick=pool[k];break}}
        if(!pick)pick=pool[pool.length-1]||pool[0];
        if(pick)return{kind:"video",progressive:true,url:pick.url,height:+pick.height||0,mimeType:String(pick.mimeType||"video/mp4").split(";")[0]||"video/mp4",title:d.title||"",via:"piped"};
        lastErr=new Error("No Piped video stream");
      }catch(e){lastErr=e;continue}
    }
    throw lastErr||new Error("Piped lookup failed.");
  }

  async function resolveYouTubeDirect(pageUrl,wantAudio,maxHeight){
    var vid=ytId(pageUrl);
    if(vid){
      try{return await innertubeResolve(vid,!!wantAudio,maxHeight||720)}catch(e){if(e&&e.bot)throw e}
      try{return await pipedResolve(vid,!!wantAudio,maxHeight||720)}catch(e2){}
    }
    var eps=["https://cobalt-api.kwiatekmiki.com/","https://api.cobalt.tools/api/json"];
    for(var i=0;i<eps.length;i++){
      try{
        var r=await sFetch(eps[i],{method:"POST",headers:{"Accept":"application/json","Content-Type":"application/json"},body:JSON.stringify({url:pageUrl,downloadMode:wantAudio?"audio":"auto",videoQuality:"720",audioFormat:"mp3"})});
        if(!r.ok)continue;
        var j=null;try{j=await r.json()}catch(e){continue}
        if(j&&(j.status==="error"||j.status==="rate-limit"))continue;
        var u=(j&&(j.url||(j.response&&j.response.url)))||"";
        if(u&&/^https?:\/\//i.test(u))return{kind:wantAudio?"audio":"video",progressive:true,url:u,mimeType:wantAudio?"audio/mpeg":"video/mp4",via:"cobalt"};
      }catch(e){continue}
    }
    return null;
  }

  async function dispatch(url,body){
    var mRes=null;
    if(url==="/api/gemini/jobs"){
      var jid="local_"+uid();
      localJobs[jid]={id:jid,payload:body,cancelled:false,pendingPromptResolve:null,pendingConfirmResolve:null};
      return{jobId:jid};
    }
    var mResp=url.match(/^\/api\/gemini\/jobs\/([^/]+)\/(respond|confirm|cancel)$/);
    if(mResp){
      var jid2=decodeURIComponent(mResp[1]),act=mResp[2],job=localJobs[jid2];
      if(!job)return{ok:false};
      if(act==="respond"&&job.pendingPromptResolve){var fn=job.pendingPromptResolve;job.pendingPromptResolve=null;fn({answers:body.answers||{},skipped:!!body.skipped})}
      else if(act==="confirm"&&job.pendingConfirmResolve){var fn2=job.pendingConfirmResolve;job.pendingConfirmResolve=null;fn2(!!body.approved)}
      else if(act==="cancel"){job.cancelled=true;if(job.pendingPromptResolve){job.pendingPromptResolve({answers:{},skipped:true});job.pendingPromptResolve=null}if(job.pendingConfirmResolve){job.pendingConfirmResolve(false);job.pendingConfirmResolve=null}}
      return{ok:true};
    }
    if(url==="/api/gemini/clipper"){
      var cParts=buildClipperPrompt(body);
      mRes=await callModel("text",body.model,{contents:[{role:"user",parts:cParts}],generationConfig:{responseMimeType:"application/json"}});
      var parsed=extractJson(extractText(mRes.data),{clips:[],summary:""});
      if(!Array.isArray(parsed.clips)||!parsed.clips.length)throw new Error("AI Clipper did not return valid clips.");
      return{clips:parsed.clips,summary:parsed.summary||"AI Clipper edit ready.",model:mRes.model};
    }
    if(url==="/api/gemini/image"){
      var iparts=[];
      if(body.refDataUrl){var rpt=dataUrlToPart({dataUrl:body.refDataUrl});if(rpt)iparts.push(rpt)}
      iparts.push({text:(body.prompt||"Cinematic frame")+(body.aspect?" (Aspect ratio "+body.aspect+")":"")});
      var imgPayload={contents:[{role:"user",parts:iparts}],generationConfig:{responseModalities:["TEXT","IMAGE"]}};
      if(body.aspect)imgPayload.generationConfig.imageConfig={aspectRatio:body.aspect};
      if(body.webSearch)imgPayload.tools=[{google_search:{}}];
      try{
        mRes=await callModel("image",body.model,imgPayload);
      }catch(gErr2){
        // Same Canvas keyless limit as chat grounding: retry without it rather than failing.
        if(body.webSearch&&gErr2&&(gErr2.status===401||gErr2.status===403)){
          delete imgPayload.tools;
          mRes=await callModel("image",body.model,imgPayload);
        }else throw gErr2;
      }
      var pts=((((mRes.data||{}).candidates||[])[0]||{}).content||{}).parts||[];
      var imgPart=pts.find(function(p){return p&&p.inlineData&&p.inlineData.data});
      if(!imgPart)throw new Error(extractText(mRes.data)||"Model did not return an image.");
      var mime=imgPart.inlineData.mimeType||"image/png";
      return{dataUrl:"data:"+mime+";base64,"+imgPart.inlineData.data,mimeType:mime,text:extractText(mRes.data),model:mRes.model};
    }
    if(url==="/api/gemini/image-to-prompt"){
      var itp=[];
      var ipt=dataUrlToPart({dataUrl:body.imageDataUrl});
      if(ipt)itp.push(ipt);
      itp.push({text:"Reverse-engineer this image into a rich, detailed image-generation prompt describing subject, composition, lighting, lens, color palette, typography, and mood. "+(body.focusNotes||"")});
      mRes=await callModel("text",body.model,{contents:[{role:"user",parts:itp}]});
      return{prompt:extractText(mRes.data).trim(),model:mRes.model};
    }
    if(url==="/api/gemini/refine-prompt"){
      var rpp=[];
      if(body.refDataUrl){var rpt2=dataUrlToPart({dataUrl:body.refDataUrl});if(rpt2)rpp.push(rpt2)}
      var cnt=Math.max(1,Math.min(6,+body.batchCount||3));
      rpp.push({text:"Create "+cnt+" distinct, production-ready poster/image prompts based on: "+(body.prompt||"")+"\nConfig: "+JSON.stringify(body.config||{})+"\nReturn ONLY JSON: {\"prompts\":[\"...\"]}"});
      mRes=await callModel("text",body.model,{contents:[{role:"user",parts:rpp}],generationConfig:{responseMimeType:"application/json"}});
      var rj=extractJson(extractText(mRes.data),{prompts:[]});
      return{prompts:Array.isArray(rj.prompts)&&rj.prompts.length?rj.prompts:[body.prompt||"Cinematic poster"],model:mRes.model};
    }
    if(url==="/api/gemini/tts"){
      var vp=resolveVoicePick(body.voice||"Kore");
      var styleBits=[vp.stylePrefix||"",body.style||""].filter(Boolean).join(" ");
      var rawTxt=String(body.text||"");
      var ttsPrompt=formatInlineExpressionsPrompt(rawTxt,(styleBits||"")+(body.language?(" (Language: "+body.language+")"):""));
      mRes=await callModel("tts",body.model,{
        contents:[{role:"user",parts:[{text:ttsPrompt}]}],
        generationConfig:{responseModalities:["AUDIO"],speechConfig:{voiceConfig:{prebuiltVoiceConfig:{voiceName:vp.baseVoice||"Kore"}}}}
      });
      var tpts=((((mRes.data||{}).candidates||[])[0]||{}).content||{}).parts||[];
      var aPart=tpts.find(function(p){return p&&p.inlineData&&p.inlineData.data});
      if(!aPart)throw new Error("TTS model did not return audio.");
      var aMime=aPart.inlineData.mimeType||"audio/L16;rate=24000";
      var dataUrl=/wav|mpeg|mp3|ogg/i.test(aMime)?("data:"+aMime+";base64,"+aPart.inlineData.data):pcm16ToWavDataUrl(aPart.inlineData.data,24000);
      return{dataUrl:dataUrl,mimeType:"audio/wav",model:mRes.model};
    }
    if(url==="/api/gemini/captions"||url==="/api/gemini/captions-from-text"||url==="/api/gemini/transcribe"){
      var cpts=[];
      if(body.dataUrl){var apt=dataUrlToPart({dataUrl:body.dataUrl});if(apt)cpts.push(apt)}
      var promptCap=url==="/api/gemini/transcribe"
        ?("Transcribe this audio/video with accurate start and end timestamps in seconds."+(body.targetLanguage?" Translate to "+body.targetLanguage+".":""))
        :("Generate timed subtitle segments totaling ~"+(body.totalDur||15)+"s. "+(body.brief||body.text||"")+" "+(body.instruction||"")+(body.language||body.targetLanguage?" Language: "+(body.language||body.targetLanguage):""));
      cpts.push({text:promptCap+'\nReturn ONLY JSON: {"segments":[{"start":0,"end":2.5,"text":"..."}]}'});
      mRes=await callModel("text",body.model,{contents:[{role:"user",parts:cpts}],generationConfig:{responseMimeType:"application/json"}});
      var cj=extractJson(extractText(mRes.data),{segments:[]});
      var segs=Array.isArray(cj.segments)?cj.segments:[];
      var files=buildCaptionFiles(segs);
      return{segments:segs,srt:files.srt,vtt:files.vtt,text:segs.map(function(x){return x.text}).join(" "),model:mRes.model};
    }
    if(url==="/api/gemini/voice-clone"){
      var vpts=[];
      if(body.dataUrl){var vpt=dataUrlToPart({dataUrl:body.dataUrl});if(vpt)vpts.push(vpt)}
      var cloneAnalysisPrompt='Analyze the speaker in this audio clip carefully. Ignore any background static, hiss, echo, or room noise.\nReturn a JSON object with:\n1. "transcript": Clean, accurate transcription of the spoken words.\n2. "matchedBaseVoice": Pick the single closest matching voice name from this exact list based on gender, age, pitch, and resonance: '+VOICE_CHARACTER_BASES.join(', ')+'.\n3. "vocalStyleDirective": A detailed vocal acting instruction describing the speaker\'s exact perceived age, pitch, accent, warmth, pacing, and emotional cadence so a voice actor can replicate their identity cleanly in a studio.\n4. "summary": A brief 1-sentence summary of the detected speaker profile.';
      vpts.push({text:cloneAnalysisPrompt});
      mRes=await callModel("text",body.model,{contents:[{role:"user",parts:vpts}],generationConfig:{responseMimeType:"application/json",responseSchema:{type:"OBJECT",properties:{transcript:{type:"STRING"},matchedBaseVoice:{type:"STRING"},vocalStyleDirective:{type:"STRING"},summary:{type:"STRING"}},required:["transcript","matchedBaseVoice","vocalStyleDirective","summary"]}}});
      var vj=extractJson(extractText(mRes.data),{closestBaseVoice:"Kore",voicePersonaStyle:"natural balanced tone",summary:"Cloned voice profile",transcript:"",matchedBaseVoice:"Kore",vocalStyleDirective:""});
      var _base=(vj.matchedBaseVoice||vj.closestBaseVoice||"Kore");
      if(VOICE_CHARACTER_BASES.indexOf(_base)<0)_base="Kore";
      var prof={id:uid(),name:body.name||"Cloned Voice",closestBaseVoice:_base,voicePersonaStyle:vj.vocalStyleDirective||vj.voicePersonaStyle||"natural balanced tone",summary:vj.summary||""};
      var sampleUrl=null;
      if(body.speakText){
        try{var ttsR=await dispatch("/api/gemini/tts",{text:body.speakText,voice:prof.closestBaseVoice,style:prof.voicePersonaStyle,language:body.language});sampleUrl=ttsR.dataUrl}catch(e){}
      }
      return{profile:prof,sampleAudioDataUrl:sampleUrl,transcript:vj.transcript||""};
    }
    if(url==="/api/tools/youtube/inspect"){
      return await inspectYouTubeOembed(body.url||"");
    }
    if(url==="/api/tools/youtube/download"){
      var yInfo2=await inspectYouTubeOembed(body.url||"");
      var sSec2=typeof body.startSec==="number"&&body.startSec>0?body.startSec:0;
      var eSec2=typeof body.endSec==="number"&&body.endSec>sSec2?body.endSec:0;
      var cDur2=eSec2?Math.max(1,eSec2-sSec2):Math.max(1,yInfo2.durationSec||60);
      var wantAudio=(String(body.quality||"").toLowerCase()==="audio");
      var maxH=body.quality==="360p"?360:(body.quality==="480p"?480:(body.quality==="720p"?720:720));
      var res2=null;
      try{res2=await resolveYouTubeDirect(body.url||"",wantAudio,maxH)}catch(e){throw e}
      if(!res2||!res2.url)throw new Error("YouTube blocked a direct file for this video. Try another video, retry shortly, or upload the file directly — no watch-only reference is created.");
      if(res2.kind==="audio"){
        return{
          mode:"direct",id:"yt_"+yInfo2.videoId,url:res2.url,youtubeUrl:yInfo2.url,
          embedUrl:"https://www.youtube.com/embed/"+yInfo2.videoId,videoId:yInfo2.videoId,
          name:res2.title||yInfo2.title,title:res2.title||yInfo2.title,channel:yInfo2.channel,thumbnail:yInfo2.thumbnail,
          kind:"audio",mimeType:res2.mimeType||"audio/mp4",size:0,startSec:sSec2,
          fullDurationSec:yInfo2.durationSec||cDur2,clippedDurationSec:cDur2,transcript:[],fullTranscriptText:""
        };
      }
      return{
        mode:"direct",id:"yt_"+yInfo2.videoId,url:res2.url,pairUrl:res2.pairUrl||null,pairMimeType:res2.pairMimeType||"audio/mp4",
        youtubeUrl:yInfo2.url,embedUrl:"https://www.youtube.com/embed/"+yInfo2.videoId,videoId:yInfo2.videoId,
        name:res2.title||yInfo2.title,title:res2.title||yInfo2.title,channel:yInfo2.channel,thumbnail:yInfo2.thumbnail,
        kind:"video",mimeType:res2.mimeType||"video/mp4",size:0,startSec:sSec2,height:res2.height||0,progressive:res2.progressive!==false,
        fullDurationSec:yInfo2.durationSec||cDur2,clippedDurationSec:cDur2,transcript:[],fullTranscriptText:""
      };
    }
    throw new Error("Endpoint "+url+" requires the companion server (not available in standalone HTML mode).");
  }

  async function runLocalChatJob(p,aiMsg,opts){
    var jobId=aiMsg.jobId,job=localJobs[jobId];
    if(!job){aiMsg.done=true;aiMsg.error=true;aiMsg.text="Standalone job session expired.";opts.cleanup();if(activeId===p.id)renderMessages();return}
    var pl=job.payload||{};
    var sys=(pl.systemInstruction||"You are an expert AI Video Director inside a multi-track video studio.")+
      "\nQuestion vs build — decide FIRST: if the user is just ASKING something (a question, news, facts, advice, what/why/how — no request to create or change the video), answer it directly in chat. Do NOT touch the timeline and do NOT call edit_timeline / generate_image / generate_voice / download_web_media / download_youtube_video / transcribe / captions / clone_voice, and do NOT run a build workflow. Use web_search only when the answer needs fresh or external facts, then reply concisely with the answer plus source links. Only run the tools-and-edits workflow when the user asks to make, edit, import, or change something in the project."+
      "\nYou work FREELY and incrementally on BUILD requests: plan briefly, act with tools, review the result, continue until done."+
      " Narrate as you go with short progress notes (1-2 lines per step) so the user watches you work — never stay silent for a whole run and never dump everything only at the end."+
      " After edits that change the timeline, call review_project to verify the result before continuing."+
      " When a request is ambiguous (style, music, voice, which media, what to cut), ask 1 focused poll via ask_user_input (single/multi/text, max 3 questions per poll, max 2 polls per run) — the user can also Skip so you always proceed."+
      " Use every tool you need: edit_timeline (add_media, replace_clip_media, add_text, trim_clip, split_clip, move_clip, delete_clip, duplicate_clip, update_clip, add_effect, add_filter, tracks, set_aspect, seek), generate_image (or replace_clip_media via replaceClipId), generate_voice, transcribe_or_translate_media, generate_captions, clone_voice_profile, download_youtube_video (then trim it), download_web_media, scrape_website_url, web_search, inspect_youtube, create_script."+
      " Prefer direct timeline edits over asking; only confirm via polls when a real choice exists."+
       " Research like a real researcher: decide what you need first, then call web_search ONCE with 1-4 PROPER full queries. Every query must preserve ALL named entities from the user's question — if they ask about 'Cyberpunk news after GTA 6 release', queries must contain BOTH Cyberpunk AND GTA 6 (a GTA-only query is wrong and returns GTA-only results). Each query must still be a complete 5+ word natural question naming the entities plus intent (e.g. 'GTA 6 official launch trailer release date Rockstar 2025' NOT 'GTA VI' / 'leak' / 'Cyberpunk'). NEVER pass single keywords or 2-word fragments; if a query is rejected, rewrite it longer and more specific. web_search auto-opens the top sites for you and returns page text excerpts + discovered image/video URLs + a screenshot URL per result, so after it returns you MUST scrape_website_url the 2-3 best hits for full text, then download_web_media the best real images/videos (or screenshot) into the project instead of inventing visuals. Say what you are looking up while it runs and fold findings + sources into your final summary."+
      " End every run with a clear final message: for QUESTIONS the direct answer with source links; for BUILDS a Markdown summary of what changed."+
      " Project Scripts Library: every run also receives the project's scripts catalog (all transcripts, captions, voiceovers, STT, notes and scripts written before). ALWAYS check it first and reuse or update those instead of redoing work; use read_script for a full body. Every create_script / transcription / captions / voiceover output is auto-saved there and visible under the Scripts icon in the chat header."+
      "\nCurrent Timeline State: "+JSON.stringify(pl.timelineState||{})+
      "\nProject Scripts Library — ALWAYS check first and reuse/update instead of redoing work (use read_script for a full body): "+JSON.stringify((pl.scriptsCatalog||[]).slice(0,24))+
      "\nProject Media Catalog: "+JSON.stringify(pl.mediaCatalog||[]);
    var tools=[{functionDeclarations:[
      {name:"edit_timeline",description:"Apply one or more edits to the user's video timeline (add_media, replace_clip_media, add_text, trim_clip, split_clip, move_clip, delete_clip, duplicate_clip, update_clip, add_effect, add_filter, add_video_track, delete_video_track, set_aspect, seek). Placement rule: never overlap clips on the same layer — check Current Timeline State occupancy first; start new clips at a free gap or after the last clip on that track, or add_video_track first for a fresh layer down (the editor also auto-pushes overlaps forward).",parameters:{type:"OBJECT",properties:{summary:{type:"STRING"},ops:{type:"ARRAY",items:{type:"OBJECT",properties:{op:{type:"STRING"},clipId:{type:"STRING"},mediaId:{type:"STRING"},track:{type:"STRING"},start:{type:"NUMBER"},dur:{type:"NUMBER"},atTime:{type:"NUMBER"},text:{type:"STRING"},fx:{type:"STRING"},mask:{type:"STRING"},transition:{type:"STRING"},speed:{type:"NUMBER"},volume:{type:"NUMBER"},opacity:{type:"NUMBER"},scale:{type:"NUMBER"},x:{type:"NUMBER"},y:{type:"NUMBER"},aspect:{type:"STRING"}}}}},required:["ops"]}},
      {name:"review_project",description:"Inspect the live up-to-date timeline clips, tracks, duration, and media library mid-run.",parameters:{type:"OBJECT",properties:{focus:{type:"STRING"}}}},
      {name:"create_script",description:"Create and save a structured production script with scenes and full narration. Auto-saved into the project's Scripts library (visible under the Scripts icon) — check the library first and update rather than duplicate.",parameters:{type:"OBJECT",properties:{title:{type:"STRING"},format:{type:"STRING"},fullNarration:{type:"STRING"},scenes:{type:"ARRAY",items:{type:"OBJECT",properties:{start:{type:"NUMBER"},dur:{type:"NUMBER"},visual:{type:"STRING"},voiceover:{type:"STRING"}}}}},required:["title","fullNarration"]}},
      {name:"read_script",description:"Read the FULL body of one script/note from the project's Scripts library (the catalog with previews is in your system prompt). Use it before reusing or updating prior transcripts, captions, voiceovers or scripts.",parameters:{type:"OBJECT",properties:{scriptId:{type:"STRING",description:"The script id from the catalog"}},required:["scriptId"]}},
      {name:"ask_user_input",description:"Ask the user a structured poll or custom input question before proceeding.",parameters:{type:"OBJECT",properties:{title:{type:"STRING"},subtitle:{type:"STRING"},questions:{type:"ARRAY",items:{type:"OBJECT",properties:{id:{type:"STRING"},question:{type:"STRING"},type:{type:"STRING",description:"single, multi, or text"},options:{type:"ARRAY",items:{type:"STRING"}},allowCustom:{type:"BOOLEAN"},placeholder:{type:"STRING"}},required:["id","question"]}}},required:["title","questions"]}},
      {name:"generate_image",description:"Generate an AI image/poster/b-roll and add it to the project or replace an existing timeline clip (replaceClipId).",parameters:{type:"OBJECT",properties:{prompt:{type:"STRING"},aspectRatio:{type:"STRING"},replaceClipId:{type:"STRING"},addToTimeline:{type:"BOOLEAN"},track:{type:"STRING"},start:{type:"NUMBER"},dur:{type:"NUMBER"}},required:["prompt"]}},
      {name:"generate_voice",description:"Generate AI voiceover speech and add it to the timeline.",parameters:{type:"OBJECT",properties:{text:{type:"STRING"},voice:{type:"STRING"},style:{type:"STRING"},addToTimeline:{type:"BOOLEAN"}},required:["text"]}},
      {name:"web_search",description:"Do REAL deep web research in one call. Pass 1-4 PROPER full queries — each MUST be a complete 5+ word specific question naming the entity plus intent (e.g. 'GTA 6 official launch trailer 2 Rockstar Games release date' — NEVER a lone keyword like 'GTA VI', 'leak', 'Cyberpunk' or a 2-word fragment; such queries are rejected). Cover different angles of one goal, but EVERY query must keep ALL named entities from the user's question (e.g. a 'Cyberpunk news after GTA 6 release' question needs queries containing BOTH Cyberpunk AND GTA 6 — never GTA alone). The tool searches the live web, ranks hits by relevance to your query terms, then AUTOMATICALLY opens the top sites per query and returns for each result: title/url/snippet PLUS page text excerpt, discovered direct image/video URLs, and a page screenshot URL. If the user only asked a QUESTION, answer it directly from these results with source links — do NOT scrape/download unless you need more detail. If BUILDING, follow up with scrape_website_url on the best 2-3 hits for full text, then download_web_media for the real files. If it fails, say web search is unavailable — never invent results.",parameters:{type:"OBJECT",properties:{queries:{type:"ARRAY",items:{type:"STRING"},description:"1-4 PROPER full search questions, each 5+ words naming the entity + intent (e.g. 'GTA 6 launch trailer official Rockstar release date 2025'). Single keywords are rejected."},query:{type:"STRING",description:"Single PROPER full search question (used only if queries is omitted)"},goal:{type:"STRING",description:"What this research is for (e.g. trailer reference images)"},count:{type:"NUMBER",description:"Max results per query (default 5)"},deep:{type:"BOOLEAN",description:"Auto-open top sites for text+media+screenshots (default true). Set false for links-only fast mode."}},required:["queries"]}},
      {name:"scrape_website_url",description:"Deeply read ONE webpage: returns full text content (up to ~8000 chars), title/description, ALL discovered direct image/video/audio URLs, plus a full-page SCREENSHOT URL (thum.io) that is also auto-saved into the project media library so you (vision) can SEE the page layout and crop/reference it. After scraping, call download_web_media on the best image/video URLs to use real files on the timeline.",parameters:{type:"OBJECT",properties:{url:{type:"STRING",description:"Full http(s) URL of the page to open, read, screenshot and extract media from"}},required:["url"]}},
      {name:"download_web_media",description:"Download a direct image/video/audio file URL (one discovered via web_search/scrape_website_url, or a screenshot URL) into the project media library, optionally placing it on the timeline. Use this to get REAL files/screenshots — never hotlink.",parameters:{type:"OBJECT",properties:{url:{type:"STRING",description:"Full http(s) direct file or screenshot image URL"},kind:{type:"STRING"},addToTimeline:{type:"BOOLEAN"},track:{type:"STRING"},start:{type:"NUMBER"},dur:{type:"NUMBER"}},required:["url"]}},
      {name:"download_youtube_video",description:"Import a YouTube video (or audio-only) into the project, with optional trim range and auto-captions from its transcript.",parameters:{type:"OBJECT",properties:{url:{type:"STRING"},quality:{type:"STRING"},startSec:{type:"NUMBER"},endSec:{type:"NUMBER"},addToTimeline:{type:"BOOLEAN"},addCaptions:{type:"BOOLEAN"}},required:["url"]}},
      {name:"inspect_youtube",description:"Preview a YouTube video's title, channel, duration and thumbnail before importing.",parameters:{type:"OBJECT",properties:{url:{type:"STRING"}},required:["url"]}},
      {name:"transcribe_or_translate_media",description:"Transcribe project audio/video media into timed segments, optionally translated.",parameters:{type:"OBJECT",properties:{mediaId:{type:"STRING"},targetLanguage:{type:"STRING"},addToTimeline:{type:"BOOLEAN"}},required:["mediaId"]}},
      {name:"generate_captions",description:"Generate timed caption/title lines from a script or topic and place them on the text track.",parameters:{type:"OBJECT",properties:{text:{type:"STRING"},language:{type:"STRING"},targetDuration:{type:"NUMBER"},addToTimeline:{type:"BOOLEAN"}},required:["text"]}},
      {name:"clone_voice_profile",description:"Clone a speaker voice from project audio/video media for later voiceovers.",parameters:{type:"OBJECT",properties:{mediaId:{type:"STRING"},name:{type:"STRING"},speakText:{type:"STRING"},language:{type:"STRING"}},required:["mediaId"]}}
    ]}];
    var conv=(pl.contents||[]).map(function(c){return{role:c.role,parts:c.parts}});
    var applyBatch=async function(batch,toolObj){
      if(pl.confirmManual){
        aiMsg.pendingConfirm={batchId:batch.id,summary:batch.summary,ops:batch.ops};
        if(activeId===p.id)updateStreamUI(p,aiMsg);
        var okC=await new Promise(function(resolve){job.pendingConfirmResolve=resolve});
        aiMsg.pendingConfirm=null;
        if(!okC){toolObj.status="done";toolObj.detail="Skipped by user";return{ok:false,rejected:true}}
      }
      applyAiTimelineOps(p,aiMsg,batch);
      toolObj.status="done";toolObj.detail="Applied "+batch.ops.length+" edit(s)";
      return{ok:true,timelineState:AI.buildTimelineState(p)};
    };
    var findProjMedia=function(mid){
      if(!mid)return null;
      return (p.media||[]).find(function(x){return x.id===mid||x.artifactId===mid})||null;
    };
    try{
      for(var step=0;step<16;step++){
        if(job.cancelled)break;
        var reqBody={systemInstruction:{parts:[{text:sys}]},contents:conv,tools:tools,generationConfig:{temperature:(pl.temperature==null?0.7:+pl.temperature),maxOutputTokens:Math.max(512,Math.min(65536,+pl.maxOutputTokens||+pl.tokens||4096))}};
        if(pl.webSearch)reqBody.tools=[{google_search:{}}].concat(tools);
        var res=null;
        try{
          res=await callModel("text",pl.model,reqBody);
        }catch(gErr){
          // Canvas keyless auth covers generateContent but NOT Search grounding (401/403):
          // drop grounding once and continue with the built-in web_search research tool.
          if(pl.webSearch&&gErr&&(gErr.status===401||gErr.status===403)){
            pl.webSearch=false;
            reqBody.tools=tools;
            aiMsg.thoughtText=(aiMsg.thoughtText||"")+"\n• Search grounding is blocked here (HTTP "+gErr.status+") — researching with the web_search tool instead.";
            var gNote={text:"Note: Google Search grounding is unavailable in this session (auth blocked, HTTP "+gErr.status+"). Use your web_search tool with 2-4 full queries for any research instead."};
            if(conv.length&&conv[conv.length-1].role==="user")conv[conv.length-1].parts.push(gNote);
            else conv.push({role:"user",parts:[gNote]});
            if(activeId===p.id)updateStreamUI(p,aiMsg);
            res=await callModel("text",pl.model,reqBody);
          }else throw gErr;
        }
        var parts=((((res.data||{}).candidates||[])[0]||{}).content||{}).parts||[];
        conv.push({role:"model",parts:parts});
        var fcalls=[];
        parts.forEach(function(pt){
          if(pt&&typeof pt.text==="string"&&pt.text){
            if(pt.thought)aiMsg.thoughtText=(aiMsg.thoughtText||"")+pt.text;
            else aiMsg.text=(aiMsg.text?(aiMsg.text+"\n\n"):"")+pt.text;
          }
          if(pt&&pt.functionCall)fcalls.push(pt.functionCall);
        });
        if(activeId===p.id)updateStreamUI(p,aiMsg);
        opts.schedSave();
        if(!fcalls.length)break;
        var fnResps=[];
        for(var fi=0;fi<fcalls.length;fi++){
          if(job.cancelled)break;
          var fc=fcalls[fi],tId=uid();
          var toolObj={id:tId,name:fc.name,status:"running",detail:"Running "+fc.name+"..."};
          if(!Array.isArray(aiMsg.tools))aiMsg.tools=[];
          aiMsg.tools.push(toolObj);
          aiMsg.thoughtText=(aiMsg.thoughtText||"")+"\n• "+fc.name.replace(/_/g," ")+"…";
          if(activeId===p.id)updateStreamUI(p,aiMsg);
          var outObj={ok:true};
          try{
            var args=fc.args||{};
            if(fc.name==="edit_timeline"){
              var opsList=Array.isArray(args.ops)?args.ops:(Array.isArray(args.actions)?args.actions:[]);
              var batch={id:uid(),summary:args.summary||"Timeline update",ops:opsList};
              outObj=await applyBatch(batch,toolObj);
            }else if(fc.name==="review_project"){
              var liveSt=AI.buildTimelineState(p);
              toolObj.status="done";toolObj.detail=(liveSt.clips?liveSt.clips.length:0)+" clips · "+(liveSt.totalDur||0)+"s";
              outObj={ok:true,timeline:liveSt,mediaCount:(p.media||[]).length};
            }else if(fc.name==="create_script"){
              var scTitle=String(args.title||"Script");
              var scNar=String(args.fullNarration||"");
              var scBody="# "+scTitle+"\n\n"+scNar;
              if(Array.isArray(args.scenes)&&args.scenes.length){scBody+="\n\n## Scenes\n"+args.scenes.map(function(sn,i){return (i+1)+". ["+(+sn.start||0)+"s +"+(+sn.dur||3)+"s] "+String(sn.visual||"")+(sn.voiceover?" — VO: "+String(sn.voiceover):"")}).join("\n")}
              var savedSc=null;
              try{savedSc=saveScript(p,{title:scTitle,kind:"script",body:scBody,source:{tool:"create_script"}})}catch(eSC){}
              toolObj.status="done";toolObj.detail=String(args.title||"Script saved")+" → Scripts library";
              outObj={ok:true,title:args.title||"Script",fullNarration:args.fullNarration||"",scriptId:savedSc?savedSc.id:null};
            }else if(fc.name==="ask_user_input"){
              var prId=uid();
              aiMsg.pendingPrompt={promptId:prId,title:args.title||"Quick question",subtitle:args.subtitle||args.description||"",questions:Array.isArray(args.questions)?args.questions:[]};
              if(activeId===p.id){updateStreamUI(p,aiMsg);messagesEl.scrollTop=messagesEl.scrollHeight}
              var ans=await new Promise(function(resolve){job.pendingPromptResolve=resolve});
              aiMsg.pendingPrompt=null;
              toolObj.status="done";toolObj.detail=ans.skipped?"Skipped":"User responded";
              outObj={ok:true,skipped:!!ans.skipped,answers:ans.answers||{}};
            }else if(fc.name==="generate_image"){
              var imgR=await dispatch("/api/gemini/image",{prompt:args.prompt,aspect:args.aspectRatio||args.aspect||"16:9",model:pl.imageModel});
              var art={id:uid(),kind:"image",name:"AI Image",mime:imgR.mimeType||"image/png",dataUrl:imgR.dataUrl,url:imgR.dataUrl,replaceClipId:args.replaceClipId||undefined,track:args.track||"V1",start:args.start,dur:args.dur||4,addToTimeline:args.replaceClipId?false:(args.addToTimeline!==false)};
              opts.handleArtifact(art);
              toolObj.status="done";toolObj.detail=args.replaceClipId?"Replaced clip image":"Image generated";
              outObj={ok:true,artifactId:art.id,replacedClipId:args.replaceClipId||null};
            }else if(fc.name==="generate_voice"||fc.name==="generate_voiceover"){
              var vR=await dispatch("/api/gemini/tts",{text:args.text,voice:args.voice||pl.voice||"Kore",style:args.style,model:pl.ttsModel});
              var vArt={id:uid(),kind:"audio",name:"AI Voiceover",mime:"audio/wav",dataUrl:vR.dataUrl,url:vR.dataUrl,addToTimeline:args.addToTimeline!==false};
              opts.handleArtifact(vArt);
              toolObj.status="done";toolObj.detail="Voiceover generated → Scripts library";
              try{if(String(args.text||"").trim())saveScript(p,{title:"Voiceover — "+String(args.text||"").slice(0,50),kind:"voiceover",body:String(args.text||""),source:{tool:"generate_voice",voice:args.voice||pl.voice||"Kore",artifactId:vArt.id}})}catch(eVS){}
              outObj={ok:true,artifactId:vArt.id};
            }else if(fc.name==="web_search"){
              var wsGoal=String(args.goal||args.purpose||"").slice(0,200);
              var qList=[];
              if(Array.isArray(args.queries))args.queries.forEach(function(x){x=String(x||"").trim().replace(/\s+/g," ").slice(0,200);if(x&&qList.indexOf(x)<0)qList.push(x)});
              var qSingle=String(args.query||"").trim().replace(/\s+/g," ").slice(0,200);
              if(qSingle&&qList.indexOf(qSingle)<0)qList.unshift(qSingle);
              qList=qList.slice(0,4);
              if(!qList.length)throw new Error("Empty search query. Pass 1-4 PROPER full questions (5+ words each, e.g. 'GTA 6 official launch trailer Rockstar Games release date 2025').");
              var badQs=qList.filter(function(q){var w=q.split(" ").filter(Boolean);return w.length<3||q.length<15});
              if(badQs.length)throw new Error("Query rejected as too vague / single-keyword: '"+badQs[0]+"'. Rewrite EVERY query as a PROPER full 5+ word research question naming ALL the entities + intent (GOOD: 'Cyberpunk 2077 latest news updates after GTA 6 release 2025'; BAD: 'GTA VI', 'leak', 'Cyberpunk', 'Call of Duty', or any query that drops an entity the user named). Add words like official, trailer, release date, gameplay, review, 2025, reference. Then call web_search again with the fixed queries.");
              var perQ=Math.max(2,Math.min(6,+args.count||5)),MAXTOT=12;
              var deepOn=args.deep!==false;
              var mlDeep=async function(hit){
                try{
                  var api="https://api.microlink.io/?url="+encodeURIComponent(hit.url)+"&meta=true&screenshot=true&data.body.selector=body&data.body.attr=text";
                  var r=await fetchWithTimeout(api,{},25000);
                  if(!r.ok)return hit;
                  var j={};try{j=await r.json()}catch(ej){return hit}
                  var d=(j&&j.data)||{};
                  if(d.title)hit.title=String(d.title).slice(0,120);
                  if(d.description&&!hit.snippet)hit.snippet=String(d.description).slice(0,320);
                  var bodyTxt="";
                  if(d.body){bodyTxt=String((d.body&&d.body.body)||d.body||"").replace(/\s+/g," ").trim()}
                  if(bodyTxt&&bodyTxt.length>200)hit.textExcerpt=bodyTxt.slice(0,2000);
                  if(d.image&&d.image.url){(hit.media=hit.media||[]);if(!hit.media.some(function(m){return m.url===d.image.url}))hit.media.unshift({kind:/\.(mp4|webm|mov)(\?|#|$)/i.test(d.image.url)?"video":"image",url:d.image.url})}
                  if(d.video&&d.video.url){(hit.media=hit.media||[]);if(!hit.media.some(function(m){return m.url===d.video.url}))hit.media.push({kind:"video",url:d.video.url})}
                  if(d.screenshot&&d.screenshot.url)hit.screenshotUrl=d.screenshot.url;
                  if(d.logo&&d.logo.url&&(hit.media||[]).length<6){(hit.media=hit.media||[]);hit.media.push({kind:"image",url:d.logo.url})}
                }catch(eM){}
                if(!hit.screenshotUrl)hit.screenshotUrl="https://image.thum.io/get/width/1200/crop/800/noanimate/"+encodeURIComponent(hit.url);
                return hit;
              };
              var htmlDeepFallback=async function(hit){
                if(hit.textExcerpt&&hit.media&&hit.media.length)return hit;
                var html="";
                try{
                  var dR0=await sFetch(hit.url,{});
                  if(dR0.ok){var ct0="";try{ct0=(dR0.headers.get("content-type")||"").toLowerCase()}catch(eCT){}if(ct0.indexOf("html")>=0||ct0.indexOf("text")>=0||!ct0)html=await dR0.text()}
                }catch(e0){}
                if(!html||html.length<500)return hit;
                var txt="";
                try{txt=html.replace(/<script[\s\S]*?<\/script>/gi," ").replace(/<style[\s\S]*?<\/style>/gi," ").replace(/<[^>]+>/g," ").replace(/&quot;/g,'"').replace(/&amp;/g,"&").replace(/\s+/g," ").trim()}catch(e3){}
                if(txt&&txt.length>200&&!hit.textExcerpt)hit.textExcerpt=txt.slice(0,2000);
                try{
                  var rx=/(?:src|href|data-src|data-original)\s*=\s*["']([^"']+\.(?:mp4|webm|mov|m4v|mp3|wav|ogg|m4a|png|jpe?g|gif|webp))[^"']*["']/gi,mm,seen={};
                  (hit.media||[]).forEach(function(m){seen[m.url]=1});
                  hit.media=hit.media||[];
                  while((mm=rx.exec(html))&&hit.media.length<10){
                    var u2=mm[1];
                    if(/^data:/i.test(u2))continue;
                    try{u2=new URL(u2,hit.url).href}catch(e){continue}
                    if(seen[u2])continue;seen[u2]=1;
                    var low=u2.toLowerCase();
                    hit.media.push({kind:/\.(mp4|webm|mov|m4v)(\?|#|$)/.test(low)?"video":(/\.(mp3|wav|ogg|m4a)(\?|#|$)/.test(low)?"audio":"image"),url:u2});
                  }
                }catch(e4){}
                return hit;
              };
              var deepReadOne=async function(hit){
                hit.media=hit.media||[];
                await mlDeep(hit);
                await htmlDeepFallback(hit);
                if(!hit.screenshotUrl)hit.screenshotUrl="https://image.thum.io/get/width/1200/crop/800/noanimate/"+encodeURIComponent(hit.url);
                return hit;
              };
              var searchOne=async function(q){
                var hits=[];
                var pushH=function(t,u,sn){
                  if(!u||!/^https?:\/\//i.test(u))return;
                  if(/duckduckgo\.com\/l\//i.test(u))return;
                  if(hits.length>=perQ+2)return;
                  if(hits.some(function(x){return x.url===u}))return;
                  hits.push({title:String(t||u).slice(0,120),url:u,snippet:String(sn||"").replace(/<[^>]+>/g,"").slice(0,320),media:[],via:""});
                };
                try{
                  var sR=await sFetch("https://api.duckduckgo.com/?q="+encodeURIComponent(q)+"&format=json&no_html=1&skip_disambig=1",{});
                  var sJ={};try{sJ=await sR.json()}catch(e){sJ={}}
                  if(sJ.AbstractText&&sJ.AbstractURL)pushH(sJ.Heading||"Overview",sJ.AbstractURL,sJ.AbstractText);
                  if(Array.isArray(sJ.Results)){for(var rk=0;rk<sJ.Results.length&&hits.length<perQ;rk++){var sr=sJ.Results[rk];if(sr&&sr.FirstURL)pushH((sr.Text&&String(sr.Text).split(" - ")[0])||sr.FirstURL,sr.FirstURL,sr.Text||"")}}
                }catch(e){}
                var wUnesc=function(s){return String(s||"").replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g,"$1").replace(/&amp;/g,"&").replace(/&quot;/g,'"').replace(/&#39;|&apos;/g,"'").replace(/&lt;/g,"<").replace(/&gt;/g,">")};
                var wStrip=function(s){return wUnesc(String(s||"")).replace(/<[^>]+>/g," ").replace(/\s+/g," ").trim()};
                try{
                  var gR=await sFetch("https://news.google.com/rss/search?q="+encodeURIComponent(q)+"&hl=en-US&gl=US&ceid=US:en",{});
                  if(gR&&gR.ok){
                    var gX=await gR.text();
                    var gItems=gX.match(/<item>[\s\S]*?<\/item>/g)||[];
                    for(var gI=0;gI<gItems.length&&hits.length<perQ+2;gI++){
                      var gIt=gItems[gI];
                      var gT=wStrip(((gIt.match(/<title>([\s\S]*?)<\/title>/)||[])[1]||""));
                      var gL=wStrip(((gIt.match(/<link>([\s\S]*?)<\/link>/)||[])[1]||""));
                      var gD=((gIt.match(/<pubDate>([^<]*)<\/pubDate>/)||[])[1]||"").trim();
                      var gS=wStrip(((gIt.match(/<source[^>]*>([^<]*)<\/source>/)||[])[1]||""));
                      if(gT&&/^https?:\/\//i.test(gL)){
                        pushH(gT,gL,"Fresh via Google News"+(gS?" · "+gS:"")+(gD?" · "+gD.slice(0,16):"")+" — "+gT.slice(0,140));
                      }
                    }
                  }
                }catch(eGN){}
                try{
                  var wR=await sFetch("https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch="+encodeURIComponent(q)+"&format=json&origin=*&srlimit="+perQ+"&srprop=snippet",{});
                  var wJ={};try{wJ=await wR.json()}catch(e2){wJ={}}
                  var wHits=(wJ.query&&wJ.query.search)||[];
                  for(var hi=0;hi<wHits.length&&hits.length<perQ+2;hi++){
                    var h=wHits[hi];
                    var wUrl="https://en.wikipedia.org/wiki/"+encodeURIComponent(String(h.title||"").replace(/ /g,"_"));
                    var wsn=String(h.snippet||"").replace(/<[^>]+>/g,"").replace(/&quot;/g,'"').replace(/&amp;/g,"&");
                    pushH(h.title,wUrl,wsn);
                  }
                }catch(e3){}
                try{
                  var nR=await sFetch("https://hn.algolia.com/api/v1/search?query="+encodeURIComponent(q)+"&tags=story&hitsPerPage="+perQ,{});
                  if(nR&&nR.ok){var nJ={};try{nJ=await nR.json()}catch(en){}var nh=(nJ&&nJ.hits)||[];for(var ni=0;ni<nh.length&&hits.length<perQ+2;ni++){var it=nh[ni];var iu=it.url||("https://news.ycombinator.com/item?id="+it.objectID);if(iu)pushH(it.title||"HN discussion",iu,"HN "+(it.points||0)+"pts · "+(it.num_comments||0)+" comments · "+(it.author||"")+" — "+String(it.title||""))}}
                }catch(eN){}
                try{
                  var sR2=await sFetch("https://api.stackexchange.com/2.3/search/advanced?order=desc&sort=relevance&q="+encodeURIComponent(q)+"&site=stackoverflow&pagesize="+Math.min(perQ,5),{});
                  if(sR2&&sR2.ok){var sJ2={};try{sJ2=await sR2.json()}catch(es){}var si=(sJ2&&sJ2.items)||[];for(var qi2=0;qi2<si.length&&hits.length<perQ+2;qi2++){var st=si[qi2];if(st.link)pushH(st.title||"StackOverflow",st.link,"SO score "+(st.score||0)+" · "+(st.answer_count||0)+" answers · "+String(st.title||""))}}
                }catch(eS){}
                try{
                  var dR2=await sFetch("https://html.duckduckgo.com/html/?q="+encodeURIComponent(q),{});
                  if(dR2&&dR2.ok){
                    var dH=await dR2.text();
                    var dSeen=0;
                    var aRx=/<a[^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/gi,am;
                    while((am=aRx.exec(dH))&&hits.length<perQ+2&&dSeen<300){
                      dSeen++;
                      if(am[0].indexOf("result__a")<0)continue;
                      var mu=am[1].match(/[?&]uddg=([^&]+)/);
                      var realU=mu?mu[1]:am[1];
                      try{realU=decodeURIComponent(realU)}catch(eU){}
                      try{realU=decodeURIComponent(realU)}catch(eU2){}
                      realU=wUnesc(realU);
                      if(!/^https?:\/\//i.test(realU))continue;
                      if(/duckduckgo\.com/.test(realU))continue;
                      var aT=wStrip(am[2]);
                      if(!aT)continue;
                      var snM=dH.slice(am.index,am.index+3000).match(/result__snippet[^>]*>([\s\S]*?)<\/a>/i);
                      pushH(aT,realU,snM?wStrip(snM[1]).slice(0,320):aT.slice(0,140));
                    }
                  }
                }catch(eDD){}
                try{
                  var oR=await sFetch("https://api.openverse.org/v1/images/?q="+encodeURIComponent(q)+"&page_size="+perQ,{});
                  if(oR&&oR.ok){var oJ={};try{oJ=await oR.json()}catch(e4){oJ={}}var ors=oJ.results||oJ.hits||[];for(var oi=0;oi<ors.length&&hits.length<perQ+2;oi++){var ov=ors[oi];var ovu=ov.foreign_landing_url||ov.url;if(ovu)pushH(ov.title||"Openverse image",ovu,(ov.creator||"")+" licensed image")}}
                }catch(e5){}
                return hits.slice(0,perQ+2);
              };
              var wsStop={any:1,latest:1,news:1,updates:1,update:1,from:1,after:1,about:1,what:1,when:1,with:1,and:1,the:1,for:1,are:1,you:1,has:1,have:1,was:1,were:1,will:1,there:1,this:1,that:1,video:1,just:1,like:1};var wsTerms=function(q){var seen={},terms=[];String(q||'').toLowerCase().split(/[^a-z0-9]+/).forEach(function(w){if(!w)return;if(wsStop[w])return;if(w.length<2&&!(w>='0'&&w<='9'))return;if(seen[w])return;seen[w]=1;terms.push(w)});return terms};var wsHay=function(h){return {t:String((h&&h.title)||'').toLowerCase(),u:String((h&&h.url)||'').toLowerCase(),s:String((h&&h.snippet)||'').toLowerCase()}};var wsTermHit=function(hay,term){if(hay.t.indexOf(term)>=0||hay.u.indexOf(term)>=0||hay.s.indexOf(term)>=0)return true;if(term==='gta'&&(hay.t.indexOf('grand theft auto')>=0||hay.s.indexOf('grand theft auto')>=0||hay.s.indexOf('rockstar')>=0))return true;if(term==='cyberpunk'&&(hay.t.indexOf('cyberpunk 2077')>=0||hay.s.indexOf('cyberpunk 2077')>=0||hay.s.indexOf('cd projekt')>=0||hay.s.indexOf('cdprojekt')>=0))return true;return false};var wsRel=function(terms,h){var hay=wsHay(h),sc=0;for(var i=0;i<terms.length;i++){var w=terms[i],inT=hay.t.indexOf(w)>=0,inU=hay.u.indexOf(w)>=0,inS=hay.s.indexOf(w)>=0;if(w==='gta'&&!inT&&!inU&&!inS){if(hay.t.indexOf('grand theft auto')>=0){inT=true}else if(hay.s.indexOf('grand theft auto')>=0||hay.s.indexOf('rockstar')>=0){inS=true}}if(!(inT||inU||inS))continue;if(inT)sc+=3;if(inU)sc+=2;if(inS)sc+=1}var sn=String((h&&h.snippet)||'').toLowerCase();if(sn.indexOf('fresh via google news')===0||sn.indexOf('google news')>=0)sc+=2;return sc};var sRes=[],wsBreak=[];
              for(var qi=0;qi<qList.length;qi++){
                var qq=qList[qi];
                toolObj.detail="search "+(qi+1)+"/"+qList.length+": "+qq.slice(0,42);
                if(activeId===p.id)updateStreamUI(p,aiMsg);
                var qHits=[];
                try{qHits=await searchOne(qq)}catch(eq){qHits=[]}try{var _terms=wsTerms(qq);qHits.forEach(function(h){try{h._rel=wsRel(_terms,h)}catch(eR){h._rel=0}});qHits.sort(function(a,b){return ((b&&b._rel)||0)-((a&&a._rel)||0)});if(qHits.some(function(h){return ((h&&h._rel)||0)>0})){var _kept=qHits.filter(function(h){return ((h&&h._rel)||0)>0});if(_kept.length)qHits=_kept}}catch(eRank){}
                if(deepOn&&qHits.length){
                  var deepN=Math.min(qHits.length,2);
                  for(var di=0;di<deepN;di++){
                    toolObj.detail="opening site "+(di+1)+"/"+deepN+": "+String(qHits[di].url).slice(0,44);
                    if(activeId===p.id)updateStreamUI(p,aiMsg);
                    try{await deepReadOne(qHits[di])}catch(eDr){}
                  }
                  aiMsg.thoughtText=(aiMsg.thoughtText||"")+"\n• Searched \""+qq.slice(0,90)+"\" — "+qHits.length+" relevant hit(s)"+(qHits.length?(" (top: "+String(qHits[0].title||qHits[0].url).slice(0,80)+")"):"")+", opened top "+deepN+" for text + media + screenshots";
                }else{
                  aiMsg.thoughtText=(aiMsg.thoughtText||"")+"\n• Searched \""+qq.slice(0,90)+"\" — "+qHits.length+" relevant hit(s)"+(qHits.length?(" (top: "+String(qHits[0].title||qHits[0].url).slice(0,80)+")"):"");
                }
                var kept=0;
                qHits.forEach(function(hh){
                  if(sRes.length>=MAXTOT)return;
                  if(sRes.some(function(x){return x.url===hh.url}))return;
                  sRes.push(hh);kept++;
                });
                wsBreak.push({query:qq,hits:qHits.length,kept:kept,deepOpened:deepOn?Math.min(qHits.length,2):0});
                if(!Array.isArray(aiMsg.sources))aiMsg.sources=[];
                sRes.forEach(function(r){if(!aiMsg.sources.some(function(s){return s.url===r.url}))aiMsg.sources.push({title:r.title,url:r.url})});
                toolObj.detail="search "+(qi+1)+"/"+qList.length+" done · "+sRes.length+" result(s)";
                if(activeId===p.id)updateStreamUI(p,aiMsg);
              }
              try{sRes.sort(function(a,b){return ((b&&b._rel)||0)-((a&&a._rel)||0)})}catch(eSort){}
              if(!sRes.length)throw new Error("Live web search returned no usable results in this browser (every search source was unreachable or empty). Tell the user plainly that web search is unavailable right now — do not invent results, links, quotes, or facts.");
              toolObj.status="done";toolObj.detail=sRes.length+" result(s) · "+qList.length+" proper querie(s) · top sites opened";
              outObj={ok:true,goal:wsGoal,query:qList[0]||"",queries:qList,breakdown:wsBreak,results:sRes,next:"If the user only asked a QUESTION, answer it now directly from these ranked results with source links — do NOT scrape or download unless you need more detail. If BUILDING, scrape_website_url the 2-3 most relevant URLs for full text + screenshot, then download_web_media the best direct image/video URLs."};
            }else if(fc.name==="scrape_website_url"){
              var pageUrl=String(args.url||"").trim();
              if(!/^https?:\/\//i.test(pageUrl))throw new Error("Provide a full http(s) URL to scrape.");
              toolObj.detail="opening "+pageUrl.slice(0,48);
              if(activeId===p.id)updateStreamUI(p,aiMsg);
              var mlTitle="",mlDesc="",mlShot="",mlImg="",mlVideo="",mlBody="";
              try{
                var mlApi="https://api.microlink.io/?url="+encodeURIComponent(pageUrl)+"&meta=true&screenshot=true&data.body.selector=body&data.body.attr=text";
                var mlR=await fetchWithTimeout(mlApi,{},25000);
                if(mlR.ok){var mlJ={};try{mlJ=await mlR.json()}catch(em){}var mld=(mlJ&&mlJ.data)||{};if(mld.title)mlTitle=String(mld.title);if(mld.description)mlDesc=String(mld.description);if(mld.screenshot&&mld.screenshot.url)mlShot=mld.screenshot.url;if(mld.image&&mld.image.url)mlImg=mld.image.url;if(mld.video&&mld.video.url)mlVideo=mld.video.url;if(mld.body)mlBody=String((mld.body&&mld.body.body)||mld.body||"").replace(/\s+/g," ").trim()}
              }catch(eMl){}
              var html="";
              try{
                var dR0=await sFetch(pageUrl,{});
                if(dR0.ok){var ct0="";try{ct0=(dR0.headers.get("content-type")||"").toLowerCase()}catch(eCT){}if(ct0.indexOf("html")>=0||ct0.indexOf("text")>=0||!ct0)html=await dR0.text()}
              }catch(e0){}
              if(!html){
                var relays=[function(u){return "https://api.allorigins.win/get?url="+encodeURIComponent(u)},function(u){return "https://api.codetabs.com/v1/proxy?quest="+encodeURIComponent(u)},function(u){return "https://api.allorigins.win/raw?url="+encodeURIComponent(u)}];
                for(var Gi=0;Gi<relays.length&&!html;Gi++){
                  try{
                    var prx=await fetchWithTimeout(relays[Gi](pageUrl),{},12000);
                    if(!prx.ok)continue;
                    if(Gi===0){var pj={};try{pj=await prx.json()}catch(ep){continue}html=String((pj&&pj.contents)||"")}
                    else html=await prx.text();
                    if(html&&html.length<400)html="";
                  }catch(e1){continue}
                }
              }
              if(!html&&!mlBody&&!mlDesc)throw new Error("Could not fetch that page from this browser (site blocks cross-origin reads and the screenshot service has no copy). Ask the user to paste the text or attach it as PDF/text instead.");
              html=html||"";
              var txt=html?html.replace(/<script[\s\S]*?<\/script>/gi," ").replace(/<style[\s\S]*?<\/style>/gi," ").replace(/<[^>]+>/g," ").replace(/&quot;/g,'"').replace(/&amp;/g,"&").replace(/\s+/g," ").trim().slice(0,8000):"";
              if(!txt&&mlBody)txt=mlBody.slice(0,8000);
              var title=(html.match(/<title[^>]*>([\s\S]*?)<\/title>/i)||[])[1]||mlTitle||pageUrl;
              title=String(title).replace(/\s+/g," ").trim();
              var descM=html.match(/<meta[^>]+(?:name|property)=["'](?:description|og:description)["'][^>]*content=["']([^"']+)/i);
              var desc=descM?descM[1]:(mlDesc||"");
              var media=[],seen={};
              if(mlImg&&!seen[mlImg]){seen[mlImg]=1;media.push({kind:/\.(mp4|webm|mov)(\?|#|$)/i.test(mlImg)?"video":"image",url:mlImg})}
              if(mlVideo&&!seen[mlVideo]){seen[mlVideo]=1;media.push({kind:"video",url:mlVideo})}
              if(html){
                var rx=/(?:src|href|data-src|data-original)\s*=\s*["']([^"']+\.(?:mp4|webm|mov|m4v|mp3|wav|ogg|m4a|png|jpe?g|gif|webp))[^"']*["']/gi,mm;
                while((mm=rx.exec(html))&&media.length<20){
                  var u2=mm[1];
                  if(/^data:/i.test(u2))continue;
                  try{u2=new URL(u2,pageUrl).href}catch(e){continue}
                  if(seen[u2])continue;seen[u2]=1;
                  var low2=u2.toLowerCase();
                  media.push({kind:/\.(mp4|webm|mov|m4v)(\?|#|$)/.test(low2)?"video":(/\.(mp3|wav|ogg|m4a)(\?|#|$)/.test(low2)?"audio":"image"),url:u2});
                }
              }
              var shotUrl=mlShot||("https://image.thum.io/get/width/1200/crop/800/noanimate/"+encodeURIComponent(pageUrl));
              var shotMediaId=null;
              try{
                var shotR=await sFetch(shotUrl,{});
                if(shotR.ok){
                  var shotBlob=await shotR.blob();
                  if(shotBlob&&shotBlob.size>4000&&shotBlob.size<12*1024*1024){
                    shotMediaId=uid();
                    try{await MediaDB.put(shotMediaId,shotBlob)}catch(ep2){shotMediaId=null}
                    if(shotMediaId){
                      try{MEDIA_URLS[shotMediaId]=URL.createObjectURL(shotBlob)}catch(eU){}
                      p.media.unshift({id:shotMediaId,kind:"image",name:"Screenshot — "+String(title).slice(0,50),size:shotBlob.size||0,mime:shotBlob.type||"image/png",url:"",thumbUrl:"",dur:4,screenshotOf:pageUrl});
                      p.updated=now();save();
                      if(activeId===p.id){try{renderEditor()}catch(er){}}
                    }
                  }else shotMediaId=null;
                }
              }catch(eShot){shotMediaId=null}
              if(!Array.isArray(aiMsg.sources))aiMsg.sources=[];
              if(!aiMsg.sources.some(function(s){return s.url===pageUrl}))aiMsg.sources.push({title:String(title).slice(0,90),url:pageUrl});
              toolObj.status="done";toolObj.detail=media.length+" media · screenshot "+(shotMediaId?"saved":"linked");
              outObj={ok:true,url:pageUrl,title:String(title).slice(0,140),description:String(desc).slice(0,300),textContent:txt,media:media,screenshotUrl:shotUrl,screenshotMediaId:shotMediaId,next:shotMediaId?("Screenshot saved as mediaId "+shotMediaId+" — you can SEE it in the media catalog and add it to the timeline with edit_timeline, or crop it by downloading then re-adding. Download the best media[] URLs with download_web_media for real files."):("Open screenshotUrl in download_web_media to save the page screenshot, and download the best media[] URLs for real files.")};
            }else if(fc.name==="download_web_media"){
              var dUrl=String(args.url||args.mediaUrl||"").trim();
              if(!/^https?:\/\//i.test(dUrl))throw new Error("Provide a full http(s) media URL.");
              if(/(youtube\.com|youtu\.be)/i.test(dUrl)){
                var yR=await dispatch("/api/tools/youtube/download",{url:dUrl,quality:args.kind==="audio"?"audio":"auto"});
                var ybR=await CANVAS_RT.streamFetch(yR.url);
                if(!ybR.ok)throw new Error("YouTube file download failed (HTTP "+ybR.status+")");
                var ybBlob=new Blob([await ybR.arrayBuffer()],{type:(yR.mimeType||"video/mp4").split(";")[0]});
                var ybMid=uid();
                await MediaDB.put(ybMid,ybBlob);
                try{MEDIA_URLS[ybMid]=URL.createObjectURL(ybBlob)}catch(e3){}
                var ybKind=yR.kind==="audio"?"audio":"video";
                p.media.unshift({id:ybMid,kind:ybKind,name:yR.title||"YouTube import",size:ybBlob.size||0,mime:yR.mimeType||(ybKind==="audio"?"audio/mp4":"video/mp4"),url:"",youtubeUrl:yR.youtubeUrl,youtubeId:yR.videoId,thumbUrl:yR.thumbnail||"",dur:yR.clippedDurationSec||yR.fullDurationSec||10});
                if(ybKind==="video"&&yR.pairUrl){
                  var ybpR=await CANVAS_RT.streamFetch(yR.pairUrl);
                  if(ybpR.ok){
                    var ybpBlob=new Blob([await ybpR.arrayBuffer()],{type:(yR.pairMimeType||"audio/mp4").split(";")[0]});
                    var ybpMid=uid();
                    await MediaDB.put(ybpMid,ybpBlob);
                    try{MEDIA_URLS[ybpMid]=URL.createObjectURL(ybpBlob)}catch(e4){}
                    p.media.unshift({id:ybpMid,kind:"audio",name:(yR.title||"YouTube import")+" (audio)",size:ybpBlob.size||0,mime:yR.pairMimeType||"audio/mp4",url:"",dur:yR.clippedDurationSec||yR.fullDurationSec||10,thumbUrl:"",youtubeId:yR.videoId});
                  }
                }
                p.updated=now();save();
                if(activeId===p.id)renderEditor();
                toolObj.status="done";toolObj.detail="YouTube file saved";
                outObj={ok:true,mediaId:ybMid,youtube:true,title:yR.title};
              }else{
                var dR=await sFetch(dUrl,{});
                if(!dR.ok)throw new Error("Download failed (HTTP "+dR.status+").");
                var blob=await dR.blob();
                if(!blob.size)throw new Error("Downloaded file is empty.");
                var fname=(dUrl.split("?")[0].split("/").pop()||"media").slice(0,80)||"media";
                var kind=String(args.kind||"").toLowerCase();
                if(kind!=="video"&&kind!=="audio"&&kind!=="image")kind=detectMediaKind({type:blob.type,name:fname},"image");
                var mid=uid();
                await MediaDB.put(mid,blob);
                try{MEDIA_URLS[mid]=URL.createObjectURL(blob)}catch(e){}
                var entry={id:mid,kind:kind,name:fname,size:blob.size,mime:blob.type||guessMime(fname,kind),url:"",dur:args.dur||(kind==="image"?4:undefined),thumbUrl:kind==="image"?"":undefined};
                p.media.unshift(entry);p.updated=now();save();
                if(args.addToTimeline!==false&&(kind==="video"||kind==="image"||kind==="audio")){
                  var b2={id:uid(),summary:"Added "+fname,ops:[{op:"add_media",mediaId:mid,track:args.track||(kind==="audio"?"A1":"V1"),start:args.start,dur:args.dur}]};
                  outObj=await applyBatch(b2,toolObj);outObj.mediaId=mid;
                }else{toolObj.status="done";toolObj.detail="Saved to library";outObj={ok:true,mediaId:mid}}
              }
            }else if(fc.name==="inspect_youtube"){
              var yI=await dispatch("/api/tools/youtube/inspect",{url:args.url});
              toolObj.status="done";toolObj.detail=String(yI.title||"YouTube").slice(0,40);
              outObj={ok:true,title:yI.title,channel:yI.channel,durationSec:yI.durationSec,thumbnail:yI.thumbnail,url:yI.url};
            }else if(fc.name==="download_youtube_video"){
              var yDl=await dispatch("/api/tools/youtube/download",{url:args.url,quality:(args.quality==="audio"||(args.kind==="audio"))?"audio":"auto",startSec:+args.startSec||0,endSec:+args.endSec||0});
              var yKind=yDl.kind==="audio"?"audio":"video";
              var yMid=uid();
              var yBlobR=await CANVAS_RT.streamFetch(yDl.url);
              if(!yBlobR.ok)throw new Error("YouTube file download failed (HTTP "+yBlobR.status+")");
              var yBlob=new Blob([await yBlobR.arrayBuffer()],{type:(yDl.mimeType||"video/mp4").split(";")[0]});
              await MediaDB.put(yMid,yBlob);
              try{MEDIA_URLS[yMid]=URL.createObjectURL(yBlob)}catch(ee){}
              var yEntry={id:yMid,kind:yKind,name:yDl.title||"YouTube video",size:yBlob.size||0,mime:yDl.mimeType||(yKind==="audio"?"audio/mp4":"video/mp4"),url:"",youtubeUrl:yDl.youtubeUrl,youtubeId:yDl.videoId,thumbUrl:yDl.thumbnail||"",dur:yDl.clippedDurationSec||yDl.fullDurationSec||10};
              p.media.unshift(yEntry);
              if(yDl.pairUrl){
                var yaMid=uid();
                var yaR=await CANVAS_RT.streamFetch(yDl.pairUrl);
                if(yaR.ok){
                  var yaBlob=new Blob([await yaR.arrayBuffer()],{type:(yDl.pairMimeType||"audio/mp4").split(";")[0]});
                  await MediaDB.put(yaMid,yaBlob);
                  try{MEDIA_URLS[yaMid]=URL.createObjectURL(yaBlob)}catch(ee2){}
                  p.media.unshift({id:yaMid,kind:"audio",name:(yDl.title||"YouTube video")+" (audio)",size:yaBlob.size||0,mime:yDl.pairMimeType||"audio/mp4",url:"",dur:yEntry.dur,thumbUrl:"",youtubeId:yDl.videoId});
                }else{yDl.pairUrl=null}
              }
              p.updated=now();save();
              var ops=[];
              if(args.addToTimeline!==false){
                var yDur=Math.max(1,yDl.clippedDurationSec||yDl.fullDurationSec||10);
                var yOp={op:"add_media",mediaId:yMid,track:yKind==="audio"?"A1":"V1",dur:yDur};
                if(yDl.startSec)yOp.mediaOffset=yDl.startSec;
                ops.push(yOp);
                if(yKind==="video"&&yDl.pairUrl){
                  var yAOp={op:"add_media",mediaId:yaMid,track:"A1",dur:yDur};
                  if(yDl.startSec)yAOp.mediaOffset=yDl.startSec;
                  ops.push(yAOp);
                }
              }
              if(args.addCaptions&&Array.isArray(yDl.transcript)&&yDl.transcript.length){
                yDl.transcript.slice(0,60).forEach(function(sg){
                  ops.push({op:"add_text",text:String(sg.text||""),start:Math.max(0,(+args.startSec||0)+(+sg.start||0)),dur:Math.max(0.8,(+sg.dur||2.4)),track:"T1"});
                });
              }
              try{if(Array.isArray(yDl.transcript)&&yDl.transcript.length)saveScript(p,{title:"Transcript — "+(yDl.title||"YouTube video"),kind:"transcription",body:(yDl.fullTranscriptText?String(yDl.fullTranscriptText).slice(0,8000)+"\n\n--- timed ---\n":"")+segsToScriptBody(yDl.transcript),source:{tool:"download_youtube_video",url:args.url}})}catch(eYT){}
              if(ops.length){var yB={id:uid(),summary:"YouTube: "+(yDl.title||"import"),ops:ops};outObj=await applyBatch(yB,toolObj);outObj.mediaId=yMid;outObj.title=yDl.title}
              else{toolObj.status="done";toolObj.detail="Saved to library";outObj={ok:true,mediaId:yMid,title:yDl.title}}
            }else if(fc.name==="transcribe_or_translate_media"){
              var tM=findProjMedia(args.mediaId)||(p.media||[]).find(function(x){return x.kind==="audio"||x.kind==="video"});
              if(!tM)throw new Error("No audio/video media found. Import media first.");
              var tDu=await MediaDB.dataUrlFor(tM.id,25*1024*1024);
              var tBody={targetLanguage:args.targetLanguage||"",totalDur:tM.dur};
              if(tDu)tBody.dataUrl=tDu;else throw new Error("Could not read media bytes for transcription.");
              var tR=await dispatch("/api/gemini/transcribe",tBody);
              var tSegs=Array.isArray(tR.segments)?tR.segments:[];
              if(args.addToTimeline&&tSegs.length){
                var tOps=tSegs.slice(0,80).map(function(sg){return{op:"add_text",text:String(sg.text||""),start:Math.max(0,+sg.start||0),dur:Math.max(0.8,(+sg.end||0)-(+sg.start||0)||2.4),track:"T1"}});
                var tB={id:uid(),summary:"Transcribed "+(tM.name||"media"),ops:tOps};outObj=await applyBatch(tB,toolObj);outObj.segments=tSegs;
              }else{toolObj.status="done";toolObj.detail=tSegs.length+" segment(s)";outObj={ok:true,mediaId:tM.id,segments:tSegs}}
              try{if(tSegs.length)saveScript(p,{title:"Transcript — "+(tM.name||"media"),kind:"transcription",body:(args.targetLanguage?("Translation ("+args.targetLanguage+")\n\n"):"")+segsToScriptBody(tSegs),source:{tool:"transcribe_or_translate_media",mediaId:tM.id}})}catch(eSS){}
            }else if(fc.name==="generate_captions"){
              var capTxt=String(args.text||args.brief||args.topic||"");
              if(!capTxt)throw new Error("Provide caption text or a topic/brief.");
              var cDur=Math.max(3,+args.targetDuration||+args.totalDur||Math.max(3,edTotal()));
              var cR=await dispatch("/api/gemini/captions-from-text",{text:capTxt,targetLanguage:args.language||"",totalDur:cDur,instruction:args.style||""});
              var cSegs=Array.isArray(cR.segments)?cR.segments:[];
              if(!cSegs.length)throw new Error("Caption model returned no lines.");
              if(args.addToTimeline!==false){
                var cOps=cSegs.map(function(sg){return{op:"add_text",text:String(sg.text||""),start:Math.max(0,+sg.start||0),dur:Math.max(0.8,(+sg.end||0)-(+sg.start||0)||2.5),track:"T1"}});
                var cB={id:uid(),summary:"AI captions ("+cSegs.length+" lines)",ops:cOps};outObj=await applyBatch(cB,toolObj);outObj.segments=cSegs;
              }else{toolObj.status="done";toolObj.detail=cSegs.length+" line(s)";outObj={ok:true,segments:cSegs}}
              try{if(cSegs.length)saveScript(p,{title:"Captions — "+String(capTxt).slice(0,50),kind:"captions",body:(args.language?("Language: "+args.language+"\n\n"):"")+segsToScriptBody(cSegs),source:{tool:"generate_captions"}})}catch(eCS){}
            }else if(fc.name==="clone_voice_profile"){
              var cM=findProjMedia(args.mediaId)||(p.media||[]).find(function(x){return x.kind==="audio"||x.kind==="video"});
              if(!cM)throw new Error("No audio/video media found for voice cloning.");
              var cDu=await MediaDB.dataUrlFor(cM.id,25*1024*1024);
              if(!cDu)throw new Error("Could not read media bytes for voice cloning.");
              var cR2=await dispatch("/api/gemini/voice-clone",{dataUrl:cDu,name:args.name||("Voice from "+(cM.name||"clip")),speakText:args.speakText||"",language:args.language||""});
              if(cR2&&cR2.profile)applyAiVoiceProfile(aiMsg,cR2.profile);
              toolObj.status="done";toolObj.detail=String((cR2&&cR2.profile&&cR2.profile.name)||"Voice saved");
              try{if(cR2&&cR2.transcript)saveScript(p,{title:"STT — "+(cR2.profile&&cR2.profile.name||cM.name||"voice sample"),kind:"stt",body:String(cR2.transcript),source:{tool:"clone_voice_profile",mediaId:cM.id}})}catch(eST){}
              outObj={ok:true,profile:(cR2&&cR2.profile)||null};
            }else if(fc.name==="read_script"){
              var scGot=getScriptById(p,String(args.scriptId||""));
              if(!scGot)throw new Error("Script not found. Check the Project Scripts Library catalog in your system prompt for a valid id.");
              toolObj.status="done";toolObj.detail=String(scGot.title||"script").slice(0,40);
              outObj={ok:true,id:scGot.id,title:scGot.title,kind:scGot.kind,body:scGot.body,updated:scGot.updated};
            }else{
              toolObj.status="error";toolObj.detail="Tool "+fc.name+" requires server mode";
              outObj={ok:false,error:"Tool "+fc.name+" requires companion server"};
            }
          }catch(te){
            toolObj.status="error";toolObj.detail=te&&te.message?te.message:String(te);
            outObj={ok:false,error:toolObj.detail};
          }
          if(activeId===p.id)updateStreamUI(p,aiMsg);
          fnResps.push({functionResponse:{name:fc.name,response:outObj}});
        }
        conv.push({role:"user",parts:fnResps});
      }
      aiMsg.seconds=Math.max(0.1,(now()-(aiMsg.startedAt||now()))/1000);
      aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
      maybeSignInNudge(aiMsg);
      aiMsg.done=true;aiMsg.error=false;
    }catch(e){
      aiMsg.text=(e&&e.message)?e.message:"Standalone Gemini request failed.";
      aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
      aiMsg.error=true;aiMsg.done=true;
      toast(aiMsg.text);
    }finally{
      delete localJobs[jobId];
      opts.cleanup();p.updated=now();save();
      if(activeId===p.id){renderMessages();renderEditor()}
    }
  }

  return{dispatch:dispatch,runLocalChatJob:runLocalChatJob,inspectYouTubeOembed:inspectYouTubeOembed,streamFetch:sFetch,canvasRef:{defaults:{text:DEFAULT_TEXT_MODEL,image:DEFAULT_IMAGE_MODEL,tts:DEFAULT_TTS_MODEL},modelChain:modelChain,voiceCharacterById:voiceCharacterById,resolveVoicePick:resolveVoicePick,formatInlineExpressionsPrompt:formatInlineExpressionsPrompt,voiceCount:VOICE_CHARACTERS.length,baseCount:VOICE_CHARACTER_BASES.length}};
})();
window.CANVAS_RT=CANVAS_RT;
/* dropdown + modal */
var dropRoot=document.getElementById("dropdownRootEl");
function closeMenu(){dropRoot.innerHTML=""}
document.addEventListener("click",function(e){if(!e.target.closest(".menu"))closeMenu()});
document.addEventListener("keydown",function(e){if(e.key==="Escape"){closeMenu();closeModal()}});
function openMenu(anchor,sections){closeMenu();var m=document.createElement("div");m.className="menu";sections.forEach(function(s){if(s.head){var h=document.createElement("div");h.className="menuHead";h.textContent=s.head;m.appendChild(h)}(s.items||[]).forEach(function(it){var b=document.createElement("button");if(it.danger)b.className="danger";b.innerHTML=icon(it.icon||"chev",16)+"<span>"+esc(it.label)+"</span>";b.onclick=function(ev){ev.stopPropagation();closeMenu();it.onClick&&it.onClick()};m.appendChild(b)});var sep=document.createElement("div");sep.className="sep";m.appendChild(sep)});if(m.lastChild)m.removeChild(m.lastChild);dropRoot.appendChild(m);var r=anchor.getBoundingClientRect();m.style.top=Math.min(window.innerHeight-120,r.bottom+6)+"px";m.style.left=Math.max(8,Math.min(window.innerWidth-240,r.right-220))+"px"}
var modalRoot=document.getElementById("modalRootEl");
function closeModal(){modalRoot.innerHTML="";document.getElementById("previewModalRootEl").innerHTML=""}
function openModal(o){closeModal();var back=document.createElement("div");back.className="modalBack";var mo=document.createElement("div");mo.className="modal"+(o.wide?" wide":"");var head=document.createElement("div");head.className="modalHead";var h=document.createElement("h3");h.textContent=o.title||"";head.appendChild(h);if(!o.noX){var x=document.createElement("button");x.className="iconBtn";x.style.width="32px";x.style.height="32px";x.innerHTML=icon("x",16);x.onclick=closeModal;head.appendChild(x)}mo.appendChild(head);var body=document.createElement("div");mo.appendChild(body);if(typeof o.body==="string")body.innerHTML=o.body;else if(o.body)body.appendChild(o.body);var foot=document.createElement("div");foot.className="modalFoot";(o.actions||[{label:"Close"}]).forEach(function(a){var b=document.createElement("button");b.className="btn "+(a.kind||"btn-ghost")+" btn-sm";b.innerHTML=(a.icon?icon(a.icon,15):"")+esc(a.label);b.onclick=function(){if(a.onClick)a.onClick(body);if(!a.keep)closeModal()};foot.appendChild(b)});mo.appendChild(foot);back.appendChild(mo);back.addEventListener("click",function(e){if(e.target===back)closeModal()});modalRoot.appendChild(back);var f=mo.querySelector("input,textarea");if(f)f.focus();return body}
function field(l,inner){var d=document.createElement("div");d.className="field";var x=document.createElement("label");x.textContent=l;d.appendChild(x);d.appendChild(inner);return d}
function textInput(v,ph,type){var i=document.createElement("input");i.className="inp";i.value=v||"";i.placeholder=ph||"";i.type=type||"text";return i}
function askText(t,l,init,cta){return new Promise(function(res){var w=document.createElement("div");var inp=textInput(init||"",l||"");w.appendChild(field(l||t,inp));openModal({title:t,body:w,actions:[{label:"Cancel"},{label:cta||"Save",kind:"btn-primary",icon:"check",onClick:function(){res(inp.value)}}]});var bk=modalRoot.querySelector(".modalBack");var o=setInterval(function(){if(!document.body.contains(bk)){clearInterval(o);res(null)}},200)})}
function askConfirm(t,msg,cta){return new Promise(function(res){var w=document.createElement("div");w.style.cssText="color:var(--mut);font-size:13px";w.textContent=msg;openModal({title:t,body:w,actions:[{label:"Cancel"},{label:cta||"Confirm",kind:"btn-danger",icon:"trash",onClick:function(){res(true)}}]});var bk=modalRoot.querySelector(".modalBack");var o=setInterval(function(){if(!document.body.contains(bk)){clearInterval(o);res(false)}},200)})}
/* pages nav */
function folders(){return DB.folders&&DB.folders.length?DB.folders:["General"]}
function setNav(k){["sideHomeBtn","sideTrashBtn","sideSettingsBtn","sideDocsBtn","sideAboutBtn"].forEach(function(id){var e=document.getElementById(id);if(e)e.classList.remove("active")});["mHomeBtn","mDocsBtn","mTrashBtn","mSettingsBtn","mAboutBtn"].forEach(function(id){var e=document.getElementById(id);if(e)e.classList.remove("active")});if(k==="home"){sideHomeBtn.classList.add("active");mHomeBtn.classList.add("active")}if(k==="trash"){sideTrashBtn.classList.add("active");mTrashBtn.classList.add("active")}if(k==="settings"){sideSettingsBtn.classList.add("active");mSettingsBtn.classList.add("active")}if(k==="docs"){var d=document.getElementById("sideDocsBtn");if(d)d.classList.add("active");var md=document.getElementById("mDocsBtn");if(md)md.classList.add("active")}if(k==="about"){sideAboutBtn.classList.add("active");mAboutBtn.classList.add("active")}}
function showAppPage(p){
  closeModal();closeMenu();
  if(appPage==="captions"&&p!=="captions")capStopPlayback();
  if(appPage==="clipper"&&p!=="clipper")clipStopPlayback();
  appPage=p;
  document.body.classList.toggle("in-clipper",p==="clipper");
  ["projectsPage","trashPage","aiPage","profilePage","aboutPage","docsPage","posterPage","captionsPage","clipperPage"].forEach(function(id){
    var el=document.getElementById(id);
    if(!el)return;
    var match=(id==="projectsPage"&&p==="home")||(id==="trashPage"&&p==="trash")||(id==="aiPage"&&p==="ai")||(id==="profilePage"&&p==="profile")||(id==="aboutPage"&&p==="about")||(id==="docsPage"&&p==="docs")||(id==="posterPage"&&p==="poster")||(id==="captionsPage"&&p==="captions")||(id==="clipperPage"&&p==="clipper");
    el.classList.toggle("hidden",!match);
  });
  if(p==="home"){setNav("home");renderProjects()}
  if(p==="trash"){setNav("trash");renderTrash()}
  if(p==="ai"){setNav("settings");renderAIPage()}
  if(p==="docs"){setNav("docs");initDocsHub()}
  if(p==="about"){setNav("about")}
  if(p==="poster"){setNav("home");initPosterStudio()}
  if(p==="captions"){setNav("home");initCaptionsStudio()}
  if(p==="clipper"){setNav("home");initClipperPage()}
  if(p==="profile"){setNav("profile");renderProfilePage()}
}
function goHomeAll(){edStop();teardownStageMedia();activeId=null;DB.lastProjectId=null;save();document.body.classList.remove("in-workspace");workspaceViewEl.classList.add("hidden");homeViewEl.classList.remove("hidden");document.getElementById("mobileTabsEl").classList.remove("hidden");document.getElementById("wsMobileTabsEl").classList.add("hidden");showAppPage(appPage==="about"?"about":appPage==="docs"?"docs":appPage==="ai"?"ai":appPage==="trash"?"trash":appPage==="poster"?"poster":appPage==="captions"?"captions":appPage==="clipper"?"clipper":appPage==="profile"?"profile":"home")}
/* projects + filter modal */
function listProjects(){var q=(searchInputEl.value||"").toLowerCase();var arr=DB.projects.filter(function(p){return!p.trashed});if(DB.filter)arr=arr.filter(function(p){return(p.folder||"General")===DB.filter});if(q)arr=arr.filter(function(p){return(p.name||"").toLowerCase().indexOf(q)>=0});if(DB.sort==="name")arr.sort(function(a,b){return String(a.name).localeCompare(String(b.name))});else if(DB.sort==="messages")arr.sort(function(a,b){return(b.messages||[]).length-(a.messages||[]).length});else arr.sort(function(a,b){return(b.updated||0)-(a.updated||0)});return arr}
var recentAll=false;
function projThumb(p){var m=(p.media||[]).filter(function(x){return(x.kind==="image"||x.kind==="video")&&mediaThumb(x)})[0];return m?mediaThumb(m):null}
function projDur(p){var m=0;try{((p.editor&&p.editor.clips)||[]).forEach(function(c){var e=(+c.start||0)+(+c.dur||0);if(e>m)m=e})}catch(e){}return m}
function folderItems(f){return DB.projects.filter(function(p){return!p.trashed&&(p.folder||"General")===f})}
function mkProject(name,folder){return{id:uid(),name:name||"Untitled",folder:folder||"General",created:now(),updated:now(),trashed:false,messages:[],media:[],scripts:[],ai:{model:DB.global.model,imageModel:DB.global.imageModel,ttsModel:DB.global.ttsModel,voice:DB.global.voice,tokens:DB.global.tokens,temp:DB.global.temp,system:DB.global.system},web:false,editor:{clips:[],sel:null,aspect:"16:9"}}}
function projectMenu(anchor,p){openMenu(anchor,[{items:[{icon:"chat",label:"Open",onClick:function(){openProject(p.id)}},{icon:"edit",label:"Rename",onClick:function(){renameProject(p)}},{icon:"copy",label:"Duplicate",onClick:function(){var c=JSON.parse(JSON.stringify(p));c.id=uid();c.name=(p.name||"Untitled")+" copy";c.updated=now();DB.projects.unshift(c);save();renderProjects()}}]},{head:"Move to folder",items:folders().map(function(f){return{icon:"folder",label:f,onClick:function(){p.folder=f;p.updated=now();save();renderProjects()}}})},{items:[{icon:"trash",label:"Move to trash",danger:true,onClick:function(){p.trashed=true;p.updated=now();save();renderProjects()}}]}])}
function renderProjects(){var all=DB.projects.filter(function(p){return!p.trashed});var sub=document.getElementById("hmSubEl");if(sub)sub.textContent=all.length?all.length+" project"+(all.length>1?"s":"")+" in this browser":"Create your first video below";var dayAgo=now()-86400000;var fresh=all.filter(function(p){return(p.updated||0)>=dayAgo});var badge=document.getElementById("hmBellBadge");if(badge){badge.classList.toggle("hidden",!fresh.length);badge.textContent=fresh.length>9?"9+":String(fresh.length)}var F=document.getElementById("hmFolders");if(F){F.innerHTML="";folders().forEach(function(f){var items=folderItems(f);var card=document.createElement("div");card.className="hmFolder"+(DB.filter===f?" sel":"");var cv=document.createElement("div");cv.className="hmFolderCv";var imgs=[];items.forEach(function(p){var t=projThumb(p);if(t&&imgs.length<3)imgs.push(t)});if(imgs.length){if(imgs.length===1)cv.classList.add("solo");imgs.forEach(function(t){var im=document.createElement("img");im.src=t;cv.appendChild(im)})}else{cv.classList.add("ph"+(f.length%3));cv.innerHTML=icon("folder",22)}var bb=document.createElement("span");bb.className="hmFolderBadge";bb.innerHTML=icon("image",13);cv.appendChild(bb);card.appendChild(cv);var ft=document.createElement("div");ft.className="hmFolderFt";var tx=document.createElement("div");var nm=document.createElement("div");nm.className="hmFolderNm";nm.textContent=f;tx.appendChild(nm);var ct=document.createElement("div");ct.className="hmFolderCt";ct.textContent=items.length+" item"+(items.length===1?"":"s");tx.appendChild(ct);ft.appendChild(tx);var mb=document.createElement("button");mb.className="hmDots";mb.innerHTML=icon("dots",15);mb.onclick=function(e){e.stopPropagation();openMenu(mb,[{items:[{icon:"folder",label:DB.filter===f?"Show all projects":"Show only this folder",onClick:function(){DB.filter=DB.filter===f?"":f;save();renderProjects()}},{icon:"plus",label:"New project here",onClick:function(){DB.filter=f;save();renderProjects();newProject()}}]}])};ft.appendChild(mb);card.appendChild(ft);card.onclick=function(){DB.filter=DB.filter===f?"":f;save();renderProjects()};F.appendChild(card)})}var arr=listProjects();var G=document.getElementById("homeGridEl");if(G){G.innerHTML="";var list=recentAll?arr:arr.slice(0,5);list.forEach(function(p){var row=document.createElement("div");row.className="hmRow";var th=document.createElement("div");th.className="hmRowTh";var t=projThumb(p);if(t){var im=document.createElement("img");im.src=t;th.appendChild(im)}else{th.classList.add("ph"+((p.name||"x").length%4));th.innerHTML=icon("film",20)}row.appendChild(th);var mid=document.createElement("div");mid.className="hmRowMid";var rn=document.createElement("div");rn.className="hmRowNm";rn.textContent=p.name||"Untitled";mid.appendChild(rn);var mt=document.createElement("div");mt.className="hmRowMt";var bits=[new Date(p.updated||now()).toLocaleDateString(),(p.media||[]).length+" media"];if(projDur(p)>0)bits.push(fmtMS(projDur(p)));mt.textContent=bits.join("  ·  ");mid.appendChild(mt);row.appendChild(mid);var rb=document.createElement("button");rb.className="hmDots";rb.innerHTML=icon("dots",16);rb.onclick=function(e){e.stopPropagation();projectMenu(rb,p)};row.appendChild(rb);row.onclick=function(){openProject(p.id)};G.appendChild(row)})}var rm=document.getElementById("hmRecentMore");if(rm){rm.style.display=arr.length>5?"":"none";rm.textContent=recentAll?"See Less":"See More"}var he=document.getElementById("homeEmptyEl");if(he)he.classList.toggle("hidden",arr.length>0)}
/* ================= VIDEO GENERATOR MODAL ================= */
function openVideoGeneratorModal(){
  var w=document.createElement("div");
  var titleInp=textInput("","e.g. Product Launch Teaser");
  var promptInp=document.createElement("textarea");
  promptInp.className="inp";promptInp.rows=4;
  promptInp.placeholder="Describe your video concept, scenes, pacing, voiceover tone, music mood, and edits you want the AI Director to build...";
  var row2=document.createElement("div");
  row2.style.cssText="display:grid;grid-template-columns:1fr 1fr;gap:10px";
  var aspSel=document.createElement("select");aspSel.className="inp";
  [["16:9","16:9 Widescreen"],["9:16","9:16 Reels / TikTok"],["1:1","1:1 Square"],["4:5","4:5 Social Feed"]].forEach(function(o){var op=document.createElement("option");op.value=o[0];op.textContent=o[1];aspSel.appendChild(op)});
  var durSel=document.createElement("select");durSel.className="inp";
  [["15s","~15 seconds (Short)"],["30s","~30 seconds (Ad / Reel)"],["60s","~60 seconds (Full Clip)"],["auto","Auto (Match media)"]].forEach(function(o){var op=document.createElement("option");op.value=o[0];op.textContent=o[1];durSel.appendChild(op)});
  row2.appendChild(field("Aspect Ratio",aspSel));
  row2.appendChild(field("Target Duration",durSel));

  var refMedia=[],refLinks=[],refFiles=[];
  var mediaChipRow=document.createElement("div");mediaChipRow.className="vgChipRow";
  var linkChipRow=document.createElement("div");linkChipRow.className="vgChipRow";
  var fileChipRow=document.createElement("div");fileChipRow.className="vgChipRow";

  var renderChips=function(){
    mediaChipRow.innerHTML="";
    refMedia.forEach(function(item,idx){
      var ch=document.createElement("span");ch.className="vgChip";
      if(item.thumb){var im=document.createElement("img");im.src=item.thumb;ch.appendChild(im)}
      var sp=document.createElement("span");sp.textContent=item.name+" ("+item.kind+")";ch.appendChild(sp);
      var xb=document.createElement("button");xb.type="button";xb.textContent="×";xb.onclick=function(){refMedia.splice(idx,1);renderChips()};ch.appendChild(xb);
      mediaChipRow.appendChild(ch);
    });
    linkChipRow.innerHTML="";
    refLinks.forEach(function(url,idx){
      var ch=document.createElement("span");ch.className="vgChip";
      var sp=document.createElement("span");sp.textContent=url;ch.appendChild(sp);
      var xb=document.createElement("button");xb.type="button";xb.textContent="×";xb.onclick=function(){refLinks.splice(idx,1);renderChips()};ch.appendChild(xb);
      linkChipRow.appendChild(ch);
    });
    fileChipRow.innerHTML="";
    refFiles.forEach(function(f,idx){
      var ch=document.createElement("span");ch.className="vgChip";
      var sp=document.createElement("span");sp.textContent=f.name;ch.appendChild(sp);
      var xb=document.createElement("button");xb.type="button";xb.textContent="×";xb.onclick=function(){refFiles.splice(idx,1);renderChips()};ch.appendChild(xb);
      fileChipRow.appendChild(ch);
    });
  };

  var mediaInp=document.createElement("input");mediaInp.type="file";mediaInp.multiple=true;mediaInp.accept="video/*,image/*,audio/*";mediaInp.className="hidden";
  mediaInp.onchange=async function(){
    var list=Array.prototype.slice.call(mediaInp.files||[]);
    for(var i=0;i<list.length;i++){
      var f=list[i];
      var kind=f.type.indexOf("video")===0?"video":(f.type.indexOf("audio")===0?"audio":"image");
      var thumb="";
      if(kind==="image"){try{thumb=await fileToDataUrl(f)}catch(e){}}
      refMedia.push({file:f,name:f.name,kind:kind,mime:f.type||"application/octet-stream",size:f.size||0,thumb:thumb});
    }
    mediaInp.value="";renderChips();
  };
  var mediaBtn=document.createElement("button");mediaBtn.type="button";mediaBtn.className="btn btn-ghost btn-sm";mediaBtn.innerHTML=icon("film",14)+"<span>Add Video / Image / Audio</span>";mediaBtn.onclick=function(){mediaInp.click()};
  var mediaWrap=document.createElement("div");mediaWrap.appendChild(mediaBtn);mediaWrap.appendChild(mediaInp);mediaWrap.appendChild(mediaChipRow);

  var linkBar=document.createElement("div");linkBar.style.cssText="display:flex;gap:6px";
  var linkInp=textInput("","https://youtube.com/... or reference URL");
  var linkAddBtn=document.createElement("button");linkAddBtn.type="button";linkAddBtn.className="btn btn-ghost btn-sm";linkAddBtn.innerHTML=icon("plus",14)+"<span>Add</span>";
  linkAddBtn.onclick=function(){var u=(linkInp.value||"").trim();if(!u)return;if(!/^https?:\/\//i.test(u))u="https://"+u;refLinks.push(u);linkInp.value="";renderChips()};
  linkInp.onkeydown=function(e){if(e.key==="Enter"){e.preventDefault();linkAddBtn.click()}};
  linkBar.appendChild(linkInp);linkBar.appendChild(linkAddBtn);
  var linkWrap=document.createElement("div");linkWrap.appendChild(linkBar);linkWrap.appendChild(linkChipRow);

  var fileInp=document.createElement("input");fileInp.type="file";fileInp.multiple=true;fileInp.accept=".txt,.md,.srt,.vtt,.json,.csv,.pdf,text/*";fileInp.className="hidden";
  fileInp.onchange=async function(){
    var list=Array.prototype.slice.call(fileInp.files||[]);
    for(var i=0;i<list.length;i++){
      var f=list[i],txt="";
      try{txt=(await f.text()).slice(0,12000)}catch(e){}
      refFiles.push({file:f,name:f.name,mime:f.type||"text/plain",size:f.size||0,textPreview:txt});
    }
    fileInp.value="";renderChips();
  };
  var fileBtn=document.createElement("button");fileBtn.type="button";fileBtn.className="btn btn-ghost btn-sm";fileBtn.innerHTML=icon("file",14)+"<span>Attach Scripts / Docs / Subtitles</span>";fileBtn.onclick=function(){fileInp.click()};
  var fileWrap=document.createElement("div");fileWrap.appendChild(fileBtn);fileWrap.appendChild(fileInp);fileWrap.appendChild(fileChipRow);

  w.appendChild(field("Project Title (optional)",titleInp));
  w.appendChild(field("Video Prompt & Creative Direction",promptInp));
  w.appendChild(row2);
  w.appendChild(field("Reference Media (Video, Images, Audio)",mediaWrap));
  w.appendChild(field("Reference Links",linkWrap));
  w.appendChild(field("Reference Files & Scripts",fileWrap));

  openModal({
    title:"Video Generator",
    body:w,
    actions:[
      {label:"Cancel"},
      {label:"Generate in Workspace",kind:"btn-primary",icon:"spark",onClick:async function(){
        var pr=(promptInp.value||"").trim();
        var pendingLink=(linkInp.value||"").trim();
        if(pendingLink){if(!/^https?:\/\//i.test(pendingLink))pendingLink="https://"+pendingLink;refLinks.push(pendingLink)}
        if(!pr&&!refMedia.length&&!refLinks.length&&!refFiles.length){toast("Enter a prompt or attach reference media/links/files");return}
        var pname=(titleInp.value||"").trim()||(pr?pr.slice(0,38):"AI Generated Video");
        var p=mkProject(pname,DB.filter||"General");
        p.editor.aspect=aspSel.value||"16:9";
        if(refLinks.length)p.web=true;
        DB.projects.unshift(p);save();renderProjects();
        openProject(p.id);
        var staged=[];
        var timelineStart=0;
        for(var i=0;i<refMedia.length;i++){
          var rm=refMedia[i];
          var mid=uid();
          var mObj={id:mid,kind:rm.kind,name:rm.name,size:rm.size,mime:rm.mime,dataUrl:""};
          if(rm.kind==="image"){
            mObj.dataUrl=rm.thumb||(await fileToDataUrl(rm.file));
            mObj.thumbUrl=mObj.dataUrl;
          }else{
            var blobUrl="";
            try{blobUrl=URL.createObjectURL(rm.file);MEDIA_URLS[mid]=blobUrl}catch(e){}
            try{await MediaDB.put(mid,rm.file)}catch(e){}
            try{
              var meta=await probeMediaMeta(blobUrl,rm.kind);
              if(meta&&meta.dur)mObj.dur=meta.dur;
              if(meta&&meta.thumbUrl)mObj.thumbUrl=meta.thumbUrl;
            }catch(e){}
          }
          p.media.push(mObj);
          staged.push({id:mid,kind:mObj.kind,name:mObj.name,size:mObj.size,mime:mObj.mime,dataUrl:mObj.dataUrl,dur:mObj.dur,thumbUrl:mObj.thumbUrl});
          if(mObj.kind==="video"||mObj.kind==="image"||mObj.kind==="audio"){
            addLayerFromMedia(mid,{start:mObj.kind==="audio"?0:timelineStart,x:50,y:50});
            if(mObj.kind!=="audio")timelineStart+=(+mObj.dur||4);
          }
        }
        refLinks.forEach(function(u){
          var lm={id:uid(),kind:"link",name:u,url:u,size:0,mime:"text/uri-list"};
          p.media.push(lm);staged.push(lm);
        });
        refFiles.forEach(function(rf){
          var fm={id:uid(),kind:"doc",name:rf.name,size:rf.size,mime:rf.mime,textPreview:rf.textPreview};
          p.media.push(fm);staged.push(fm);
        });
        p.updated=now();save();renderEditor();
        staging=staged.slice();renderStaging();
        var fullBrief=[];
        if(pr)fullBrief.push(pr);
        fullBrief.push("Target format: "+(aspSel.value||"16:9")+", target duration: "+(durSel.value||"auto")+".");
        if(refLinks.length)fullBrief.push("Reference links:\n"+refLinks.map(function(u){return"- "+u}).join("\n"));
        if(refFiles.length)fullBrief.push("Attached reference files: "+refFiles.map(function(f){return f.name}).join(", ")+".");
        fullBrief.push("Please plan and build the video edit directly on the timeline (generate visuals, voiceover, titles/captions, pacing, and styling as needed).");
        clearPendingAiTool(false);chatInputEl.value=fullBrief.join("\n\n");
        if(window.innerWidth<1000)switchPane("chat");
        setTimeout(function(){sendChat()},120);
      }}
    ]
  });
  setTimeout(function(){promptInp.focus()},60);
}

/* ================= AI POSTER FULL-PAGE STUDIO ================= */
var posterState={inited:false,mode:"t2i",refDataUrl:null,gallery:[],activeIdx:-1,busy:false,lastI2p:null,lastRefine:null};
function posterFlow(){showAppPage("poster")}
function setPosterMode(m){
  posterState.mode=m;
  var tabs=document.querySelectorAll("#posterModeTabs .stModeBtn");
  for(var i=0;i<tabs.length;i++)tabs[i].classList.toggle("active",tabs[i].getAttribute("data-pmode")===m);
  var cfgWrap=document.getElementById("posterConfigWrap");
  var strField=document.getElementById("posterStrengthField");
  var refLbl=document.getElementById("posterRefLabel");
  var prLbl=document.getElementById("posterPromptLabel");
  var prEl=document.getElementById("posterPromptEl");
  var refBtn=document.getElementById("posterRefineBtn");
  var runLbl=document.getElementById("posterRunLbl");
  var i2pBox=document.getElementById("posterI2pResult");
  if(m==="t2i"){
    cfgWrap.classList.remove("hidden");strField.classList.add("hidden");refBtn.classList.remove("hidden");
    refLbl.textContent="Reference Image (optional visual inspiration)";
    prLbl.textContent="Creative Prompt";
    prEl.placeholder="Describe your poster, scene, subject, typography, mood, and composition...";
    runLbl.textContent="Generate Poster"+(+document.getElementById("posterBatchEl").value>1?"s (Batch)":"");
  }else if(m==="i2i"){
    cfgWrap.classList.remove("hidden");strField.classList.remove("hidden");refBtn.classList.remove("hidden");
    refLbl.textContent="Source Image (required for Image-to-Image editing / restyling)";
    prLbl.textContent="Transformation / Editing Instructions";
    prEl.placeholder="Describe how to transform, restyle, relight, or recompose the uploaded image...";
    runLbl.textContent="Transform Image"+(+document.getElementById("posterBatchEl").value>1?" (Batch)":"");
  }else{
    cfgWrap.classList.add("hidden");refBtn.classList.add("hidden");
    refLbl.textContent="Target Image (required — AI performs a deep forensic visual study)";
    prLbl.textContent="Optional Focus Notes (e.g. 'Focus heavily on lighting, lens & poster typography')";
    prEl.placeholder="Optional: tell AI any specific details you want it to inspect closely...";
    runLbl.textContent="Deep Analyze Image → Generate Prompt";
    if(posterState.lastI2p&&i2pBox)i2pBox.classList.remove("hidden");
  }
}
function posterGetConfig(){
  return{
    mode:posterState.mode,
    model:document.getElementById("posterModelEl").value,
    aspect:document.getElementById("posterAspectEl").value,
    style:document.getElementById("posterStyleEl").value,
    lighting:document.getElementById("posterLightEl").value,
    camera:document.getElementById("posterCamEl").value,
    palette:document.getElementById("posterPaletteEl").value,
    mood:document.getElementById("posterMoodEl").value,
    layout:document.getElementById("posterLayoutEl").value,
    batch:+document.getElementById("posterBatchEl").value||1,
    strength:document.getElementById("posterStrengthEl").value,
    negative:(document.getElementById("posterNegEl").value||"").trim(),
    webSearch:!!document.getElementById("posterWebSearchEl").checked
  };
}
function posterBuildPrompt(base,cfg,varIndex,totalBatch){
  var parts=[String(base||"").trim()];
  if(cfg.mode==="i2i"&&cfg.strength)parts.push("Transformation guidance: "+cfg.strength+".");
  if(cfg.style&&cfg.style!=="Auto")parts.push("Visual style: "+cfg.style+".");
  if(cfg.lighting&&cfg.lighting!=="Auto")parts.push("Lighting: "+cfg.lighting+".");
  if(cfg.camera&&cfg.camera!=="Auto")parts.push("Camera & framing: "+cfg.camera+".");
  if(cfg.palette&&cfg.palette!=="Auto")parts.push("Color palette: "+cfg.palette+".");
  if(cfg.mood&&cfg.mood!=="Auto")parts.push("Mood & tone: "+cfg.mood+".");
  if(cfg.layout&&cfg.layout!=="None (Pure Artwork)")parts.push("Poster & typography layout: "+cfg.layout+".");
  if(cfg.negative)parts.push("Avoid: "+cfg.negative+".");
  if(totalBatch>1)parts.push("Creative variation #"+(varIndex+1)+" of "+totalBatch+": offer a distinct compelling framing and accent nuance while staying faithful to the brief.");
  return parts.filter(Boolean).join(" ");
}
function posterSetRef(dataUrl){
  posterState.refDataUrl=dataUrl||null;
  var prev=document.getElementById("posterRefPreview");
  var emp=document.getElementById("posterRefEmpty");
  var clr=document.getElementById("posterRefClearBtn");
  if(dataUrl){prev.src=dataUrl;prev.classList.remove("hidden");emp.classList.add("hidden");clr.classList.remove("hidden")}
  else{prev.src="";prev.classList.add("hidden");emp.classList.remove("hidden");clr.classList.add("hidden")}
}
function posterSetLoader(on,txt){
  posterState.busy=!!on;
  var ld=document.getElementById("posterLoader"),lt=document.getElementById("posterLoaderTxt"),rb=document.getElementById("posterRunBtn");
  if(ld)ld.classList.toggle("hidden",!on);
  if(lt&&txt)lt.textContent=txt;
  if(rb)rb.disabled=!!on;
}
function renderPosterGallery(){
  var gWrap=document.getElementById("posterGalleryWrap"),gEl=document.getElementById("posterGalleryEl");
  var mainImg=document.getElementById("posterMainImg"),emp=document.getElementById("posterStageEmpty"),acts=document.getElementById("posterImgActions");
  if(!posterState.gallery.length){
    gWrap.classList.add("hidden");mainImg.classList.add("hidden");acts.classList.add("hidden");emp.classList.remove("hidden");return;
  }
  if(posterState.activeIdx<0||posterState.activeIdx>=posterState.gallery.length)posterState.activeIdx=0;
  var cur=posterState.gallery[posterState.activeIdx];
  mainImg.src=cur.dataUrl;mainImg.classList.remove("hidden");emp.classList.add("hidden");acts.classList.remove("hidden");
  gWrap.classList.remove("hidden");gEl.innerHTML="";
  posterState.gallery.forEach(function(item,idx){
    var d=document.createElement("div");d.className="stGalItem"+(idx===posterState.activeIdx?" active":"");
    var im=document.createElement("img");im.src=item.dataUrl;d.appendChild(im);
    var sp=document.createElement("span");sp.textContent="#"+(idx+1)+" · "+item.aspect;d.appendChild(sp);
    d.onclick=function(){posterState.activeIdx=idx;renderPosterGallery()};
    gEl.appendChild(d);
  });
}
function renderPosterI2p(res){
  posterState.lastI2p=res;
  var box=document.getElementById("posterI2pResult");
  if(!res){box.classList.add("hidden");return}
  box.classList.remove("hidden");
  var html='<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;margin-bottom:8px"><b style="font-size:13px">Deep Forensic Image-to-Prompt Result</b><div style="display:flex;gap:6px;flex-wrap:wrap"><button type="button" class="btn btn-primary btn-sm" id="i2pUseT2iBtn">Use in Text-to-Image</button><button type="button" class="btn btn-ghost btn-sm" id="i2pUseI2iBtn">Use in Image-to-Image</button><button type="button" class="btn btn-ghost btn-sm" id="i2pCopyBtn">Copy Prompt</button></div></div>';
  html+='<div style="padding:10px;border-radius:10px;background:rgba(2,6,23,.55);border:1px solid var(--line);font-size:12.5px;line-height:1.6;margin-bottom:8px">'+esc(res.masterPrompt||"")+"</div>";
  if(res.styleTags&&res.styleTags.length){
    html+='<div class="stTagRow">'+res.styleTags.map(function(t){return'<span class="stTag">'+esc(t)+"</span>"}).join("")+"</div>";
  }
  html+='<div class="stAnGrid">';
  [["Subject & Details",res.subjectBreakdown],["Composition",res.composition],["Lighting",res.lighting],["Camera & Lens",res.camera],["Color Palette",res.colorPalette],["Typography",res.typography],["Mood",res.mood],["Avoid / Negative",res.negativePrompt]].forEach(function(pair){
    if(pair[1])html+='<div class="stAnItem"><b>'+esc(pair[0])+"</b><div>"+esc(pair[1])+"</div></div>";
  });
  html+="</div>";
  if(res.thoughts){
    html+='<details class="aiThink" style="margin-top:8px"><summary class="aiThinkSum"><span>AI Visual Reasoning Notes</span></summary><div class="aiThinkBody">'+esc(res.thoughts)+"</div></details>";
  }
  box.innerHTML=html;
  document.getElementById("i2pCopyBtn").onclick=function(){copyText(res.masterPrompt||"")};
  document.getElementById("i2pUseT2iBtn").onclick=function(){
    document.getElementById("posterPromptEl").value=res.masterPrompt||"";
    if(res.negativePrompt)document.getElementById("posterNegEl").value=res.negativePrompt;
    setPosterMode("t2i");toast("Loaded master prompt into Text-to-Image");
  };
  document.getElementById("i2pUseI2iBtn").onclick=function(){
    document.getElementById("posterPromptEl").value=res.masterPrompt||"";
    if(res.negativePrompt)document.getElementById("posterNegEl").value=res.negativePrompt;
    setPosterMode("i2i");toast("Loaded prompt & reference into Image-to-Image");
  };
}
function initPosterStudio(){
  if(posterState.inited){fillSelect(document.getElementById("posterModelEl"),IMAGE_MODELS,document.getElementById("posterModelEl").value||DB.global.imageModel);return}
  posterState.inited=true;
  fillSelect(document.getElementById("posterModelEl"),IMAGE_MODELS,DB.global.imageModel);
  document.getElementById("posterBackBtn").onclick=function(){showAppPage("home")};
  var tabs=document.querySelectorAll("#posterModeTabs .stModeBtn");
  for(var i=0;i<tabs.length;i++){(function(b){b.onclick=function(){setPosterMode(b.getAttribute("data-pmode"))}})(tabs[i])}
  document.getElementById("posterBatchEl").onchange=function(){setPosterMode(posterState.mode)};
  var drop=document.getElementById("posterRefDrop"),fInp=document.getElementById("posterRefFileEl");
  drop.onclick=function(){fInp.click()};
  drop.ondragover=function(e){e.preventDefault()};
  drop.ondrop=async function(e){e.preventDefault();var f=e.dataTransfer&&e.dataTransfer.files&&e.dataTransfer.files[0];if(f&&f.type.indexOf("image")===0)posterSetRef(await fileToDataUrl(f))};
  fInp.onchange=async function(){var f=fInp.files&&fInp.files[0];if(!f)return;posterSetRef(await fileToDataUrl(f));fInp.value=""};
  document.getElementById("posterRefClearBtn").onclick=function(){posterSetRef(null)};

  document.getElementById("posterRefineBtn").onclick=async function(){
    if(posterState.busy)return;
    var pr=(document.getElementById("posterPromptEl").value||"").trim();
    if(!pr&&!posterState.refDataUrl){toast("Enter a prompt or upload an image first");return}
    var cfg=posterGetConfig();
    posterSetLoader(true,"Analyzing your brief & crafting refined visual prompts...");
    try{
      var res=await AI.refinePrompt(pr,posterState.refDataUrl,cfg,Math.max(2,cfg.batch));
      posterState.lastRefine=res;
      var box=document.getElementById("posterRefineBox");
      box.classList.remove("hidden");
      var h='<div style="display:flex;align-items:center;justify-content:space-between;gap:6px;margin-bottom:6px"><b>Refined Master Prompt</b><button type="button" class="btn btn-primary btn-sm" id="posterApplyRefBtn">Apply to Prompt</button></div>';
      h+='<div style="font-size:12px;line-height:1.55;margin-bottom:6px">'+esc(res.refinedPrompt||"")+"</div>";
      if(res.explanation)h+='<div style="font-size:11px;color:var(--mut);margin-bottom:6px">'+esc(res.explanation)+"</div>";
      if(res.variations&&res.variations.length){
        h+='<div style="font-size:11px;font-weight:800;color:#a5b4fc;margin-top:6px">Click any variation to load it (or Batch Generate uses all of them):</div><div class="stVarList" id="posterVarListEl"></div>';
      }
      box.innerHTML=h;
      document.getElementById("posterApplyRefBtn").onclick=function(){
        document.getElementById("posterPromptEl").value=res.refinedPrompt||"";
        if(res.suggestedNegative&&!document.getElementById("posterNegEl").value.trim())document.getElementById("posterNegEl").value=res.suggestedNegative;
        toast("Refined prompt applied");
      };
      var vl=document.getElementById("posterVarListEl");
      if(vl&&res.variations){
        res.variations.forEach(function(v,vi){
          var vb=document.createElement("button");vb.type="button";vb.className="stVarBtn";
          vb.innerHTML="<b>Variation "+(vi+1)+":</b> "+esc(v);
          vb.onclick=function(){document.getElementById("posterPromptEl").value=v;toast("Loaded variation "+(vi+1))};
          vl.appendChild(vb);
        });
      }
      toast("Prompt refined with "+(res.variations?res.variations.length:0)+" variations");
    }catch(e){toast("Refine failed: "+(e&&e.message?e.message:"error"))}
    finally{posterSetLoader(false)}
  };

  document.getElementById("posterRunBtn").onclick=async function(){
    if(posterState.busy)return;
    var pr=(document.getElementById("posterPromptEl").value||"").trim();
    var cfg=posterGetConfig();
    if(posterState.mode==="i2p"){
      if(!posterState.refDataUrl){toast("Upload an image to analyze first");return}
      posterSetLoader(true,"Deeply studying every visual detail, lighting, lens & composition...");
      try{
        var an=await AI.imageToPrompt(posterState.refDataUrl,pr);
        renderPosterI2p(an);
        toast("Deep Image-to-Prompt complete");
      }catch(e){toast("Analysis failed: "+(e&&e.message?e.message:"error"))}
      finally{posterSetLoader(false)}
      return;
    }
    if(posterState.mode==="i2i"&&!posterState.refDataUrl){toast("Upload a source image for Image-to-Image");return}
    if(!pr&&!posterState.refDataUrl){toast("Enter a prompt first");return}
    var count=Math.max(1,Math.min(4,cfg.batch||1));
    var prompts=[];
    if(count>1&&posterState.lastRefine&&posterState.lastRefine.variations&&posterState.lastRefine.variations.length>=count){
      prompts=posterState.lastRefine.variations.slice(0,count).map(function(v,idx){return posterBuildPrompt(v,cfg,idx,count)});
    }else if(count>1){
      posterSetLoader(true,"Planning "+count+" distinct visual variations...");
      try{
        var rf=await AI.refinePrompt(pr||"Restyle the reference image",posterState.refDataUrl,cfg,count);
        posterState.lastRefine=rf;
        if(rf&&rf.variations&&rf.variations.length){
          for(var vi=0;vi<count;vi++)prompts.push(posterBuildPrompt(rf.variations[vi%rf.variations.length],cfg,vi,count));
        }
      }catch(e){}
      if(!prompts.length){for(var bi=0;bi<count;bi++)prompts.push(posterBuildPrompt(pr||"Restyle reference image",cfg,bi,count))}
    }else{
      prompts=[posterBuildPrompt(pr||"Restyle reference image",cfg,0,1)];
    }
    var generated=0;
    try{
      for(var gi=0;gi<prompts.length;gi++){
        posterSetLoader(true,"Generating image "+(gi+1)+" of "+prompts.length+" ("+cfg.aspect+")...");
        var r=await AI.generateImage(prompts[gi],posterState.refDataUrl,cfg.aspect,{model:cfg.model,webSearch:cfg.webSearch});
        if(r&&r.dataUrl){
          posterState.gallery.unshift({id:uid(),dataUrl:r.dataUrl,prompt:prompts[gi],aspect:cfg.aspect,model:cfg.model,createdAt:now()});
          posterState.activeIdx=0;
          generated++;
          renderPosterGallery();
        }
      }
      if(generated)toast("Generated "+generated+" image"+(generated>1?"s":""));
    }catch(e){toast("Generation error: "+(e&&e.message?e.message:"API error"))}
    finally{posterSetLoader(false)}
  };

  document.getElementById("posterDownloadBtn").onclick=function(){
    var cur=posterState.gallery[posterState.activeIdx];if(!cur)return;
    var a=document.createElement("a");a.href=cur.dataUrl;a.download="ai-poster-"+(posterState.activeIdx+1)+".png";a.click();
  };
  document.getElementById("posterDownloadAllBtn").onclick=function(){
    posterState.gallery.forEach(function(it,idx){setTimeout(function(){var a=document.createElement("a");a.href=it.dataUrl;a.download="ai-poster-batch-"+(idx+1)+".png";a.click()},idx*180)});
  };
  document.getElementById("posterUseAsRefBtn").onclick=function(){
    var cur=posterState.gallery[posterState.activeIdx];if(!cur)return;
    posterSetRef(cur.dataUrl);setPosterMode("i2i");toast("Loaded into Image-to-Image");
  };
  document.getElementById("posterAnalyzeResultBtn").onclick=function(){
    var cur=posterState.gallery[posterState.activeIdx];if(!cur)return;
    posterSetRef(cur.dataUrl);setPosterMode("i2p");document.getElementById("posterRunBtn").click();
  };
  document.getElementById("posterClearGalBtn").onclick=function(){posterState.gallery=[];posterState.activeIdx=-1;renderPosterGallery()};
  document.getElementById("posterToWsBtn").onclick=function(){
    var cur=posterState.gallery[posterState.activeIdx];if(!cur)return;
    var p=mkProject((document.getElementById("posterPromptEl").value||"AI Poster").slice(0,38),DB.filter||"General");
    p.editor.aspect=cur.aspect==="3:4"||cur.aspect==="9:16"?"9:16":(cur.aspect==="1:1"?"1:1":"16:9");
    var m={id:uid(),kind:"image",name:"ai-poster.png",size:cur.dataUrl.length,mime:"image/png",dataUrl:cur.dataUrl};
    p.media.push(m);
    DB.projects.unshift(p);save();renderProjects();
    openProject(p.id);switchPane("editor");
    addLayerFromMedia(m.id,{x:50,y:50,start:0});
    toast("Poster sent to Video Workspace");
  };
  setPosterMode("t2i");
}

/* ================= AUTO CAPTIONS & AUDIO TRANSCRIPTION FULL-PAGE STUDIO ================= */
var capState={
  inited:false,mediaKind:null,mediaFile:null,mediaUrl:"",mediaName:"",mediaDur:10,
  lines:[],selectedIds:{},expandedStyleId:null,curT:0,playing:false,rafId:0,lastTs:0,
  globalStyle:{fontFamily:"Inter, system-ui, sans-serif",fontSize:30,color:"#ffffff",bgColor:"#020617",bgOpacity:72,strokeColor:"#000000",y:82,bold:true,uppercase:false,shadow:true,anim:"pop"}
};
function captionFlow(){showAppPage("captions")}
function capHexToRgba(hex,op){
  var o=Math.max(0,Math.min(100,+op||0))/100;
  if(o<=0.01)return"transparent";
  var h=String(hex||"#020617").replace("#","");
  if(h.length===3)h=h[0]+h[0]+h[1]+h[1]+h[2]+h[2];
  var n=parseInt(h,16);if(isNaN(n))return"rgba(2,6,23,"+o+")";
  return"rgba("+((n>>16)&255)+","+((n>>8)&255)+","+(n&255)+","+o.toFixed(2)+")";
}
function capTotalDur(){
  var m=capState.mediaDur||0;
  capState.lines.forEach(function(l){var e=(+l.start||0)+(+l.dur||0);if(e>m)m=e});
  return Math.max(5,m);
}
function capFmtTs(sec,vtt){
  var s=Math.max(0,+sec||0);
  var hh=Math.floor(s/3600),mm=Math.floor((s%3600)/60),ss=Math.floor(s%60),ms=Math.round((s-Math.floor(s))*1000);
  if(ms>=1000){ss++;ms=0}
  var p2=function(n){return n<10?"0"+n:""+n},p3=function(n){return n<10?"00"+n:(n<100?"0"+n:""+n)};
  return p2(hh)+":"+p2(mm)+":"+p2(ss)+(vtt?".":",")+p3(ms);
}
function capParseTimeStr(s){
  var m=String(s||"").trim().replace(",",".").match(/(?:(\d+):)?(\d+):(\d+(?:\.\d+)?)/);
  if(!m)return 0;
  return(+(m[1]||0))*3600+(+(m[2]||0))*60+(+(m[3]||0));
}
function capParseSubtitleFile(text,ext){
  var out=[],raw=String(text||"").replace(/\r\n?/g,"\n").trim();
  if(!raw)return out;
  if(ext==="json"){
    try{
      var j=JSON.parse(raw);
      var arr=Array.isArray(j)?j:(Array.isArray(j.segments)?j.segments:(Array.isArray(j.captions)?j.captions:[]));
      arr.forEach(function(x){
        if(x&&x.text){out.push({id:uid(),start:Math.max(0,+x.start||0),dur:Math.max(0.5,+x.dur||((+x.end||0)-(+x.start||0))||2.4),text:String(x.text).trim(),speaker:x.speaker||"",styleOverride:null})}
      });
      if(out.length)return out;
    }catch(e){}
  }
  if(ext==="lrc"||/\[\d+:\d+(?:\.\d+)?\]/.test(raw)){
    var rows=[];
    raw.split("\n").forEach(function(ln){
      var m=ln.match(/^\[(\d+:\d+(?:\.\d+)?)\]\s*(.+)$/);
      if(m)rows.push({t:capParseTimeStr(m[1]),text:m[2].trim()});
    });
    if(rows.length){
      rows.forEach(function(r,idx){
        var nxt=rows[idx+1]?rows[idx+1].t:r.t+3;
        out.push({id:uid(),start:r.t,dur:Math.max(0.8,Math.min(6,nxt-r.t)),text:r.text,speaker:"",styleOverride:null});
      });
      return out;
    }
  }
  if(raw.indexOf("-->")>=0){
    var blocks=raw.replace(/^WEBVTT[^\n]*\n*/i,"").split(/\n\s*\n/);
    blocks.forEach(function(blk){
      var ls=blk.split("\n").map(function(x){return x.trim()}).filter(Boolean);
      var ti=ls.findIndex(function(x){return x.indexOf("-->")>=0});
      if(ti<0)return;
      var pts=ls[ti].split("-->");
      var st=capParseTimeStr(pts[0]),en=capParseTimeStr((pts[1]||"").split(/\s+/)[0]);
      var tx=ls.slice(ti+1).join(" ").replace(/<[^>]+>/g,"").trim();
      if(tx)out.push({id:uid(),start:st,dur:Math.max(0.5,en-st||2.4),text:tx,speaker:"",styleOverride:null});
    });
    if(out.length)return out;
  }
  return out;
}
function capSetStatus(txt,busy){
  var el=document.getElementById("capStatusEl");if(!el)return;
  el.innerHTML=(busy?'<span class="aiDots"><i></i><i></i><i></i></span>':"")+"<span>"+esc(txt||"")+"</span>";
}
function capEffectiveStyle(line){
  return Object.assign({},capState.globalStyle,(line&&line.styleOverride)||{});
}
function capStopPlayback(){
  capState.playing=false;
  if(capState.rafId){cancelAnimationFrame(capState.rafId);capState.rafId=0}
  var v=document.getElementById("capVideoEl"),a=document.getElementById("capAudioEl");
  if(v){try{v.pause()}catch(e){}}
  if(a){try{a.pause()}catch(e){}}
  var pb=document.getElementById("capPlayBtn");if(pb)pb.innerHTML=icon("play",16);
}
function capSyncTimeUI(){
  var tot=capTotalDur();
  var sc=document.getElementById("capScrubEl"),tl=document.getElementById("capTimeLbl");
  if(sc){sc.max=String(tot.toFixed(2));sc.value=String(Math.min(tot,capState.curT).toFixed(2))}
  if(tl)tl.textContent=fmtHund(capState.curT)+" / "+fmtHund(tot);
  capPaintOverlay();
}
function capSeek(t){
  capState.curT=Math.max(0,Math.min(capTotalDur(),+t||0));
  var v=document.getElementById("capVideoEl"),a=document.getElementById("capAudioEl");
  if(capState.mediaKind==="video"&&v&&v.readyState>=1){try{v.currentTime=Math.min(v.duration||capState.curT,capState.curT)}catch(e){}}
  if(capState.mediaKind==="audio"&&a&&a.readyState>=1){try{a.currentTime=Math.min(a.duration||capState.curT,capState.curT)}catch(e){}}
  capSyncTimeUI();
}
function capPaintOverlay(){
  var ov=document.getElementById("capOverlayEl"),inEl=document.getElementById("capOverlayIn");
  if(!ov||!inEl)return;
  var t=capState.curT;
  var activeLine=capState.lines.find(function(l){return t>=(+l.start||0)&&t<(+l.start||0)+(+l.dur||0)});
  if(!activeLine){ov.classList.add("hidden");ov.dataset.lid="";return}
  var st=capEffectiveStyle(activeLine);
  ov.classList.remove("hidden");
  ov.style.top=(+st.y||82)+"%";
  var changed=ov.dataset.lid!==activeLine.id;
  ov.dataset.lid=activeLine.id;
  var raw=st.uppercase?String(activeLine.text||"").toUpperCase():String(activeLine.text||"");
  if(st.anim==="typewriter"){
    var local=Math.max(0,t-(+activeLine.start||0));
    var frac=Math.min(1,local/Math.min(Math.max(0.3,+activeLine.dur||1)*0.75,1.8));
    inEl.textContent=raw.slice(0,Math.max(1,Math.ceil(raw.length*frac)));
  }else{
    inEl.textContent=raw;
  }
  inEl.style.fontFamily=st.fontFamily||"Inter, system-ui, sans-serif";
  inEl.style.fontSize=Math.max(12,(+st.fontSize||30)*0.75)+"px";
  inEl.style.fontWeight=st.bold===false?"500":"800";
  inEl.style.color=st.color||"#ffffff";
  inEl.style.background=capHexToRgba(st.bgColor,st.bgOpacity);
  inEl.style.webkitTextStroke=st.strokeColor?("1px "+st.strokeColor):"";
  inEl.style.textShadow=st.shadow===false?"none":"0 2px 10px rgba(0,0,0,.9)";
  if(changed){
    inEl.className="capOverlayIn"+(st.anim&&st.anim!=="none"&&st.anim!=="typewriter"?" cap-anim-"+st.anim:"");
  }
}
function renderCapLines(){
  var list=document.getElementById("capLineListEl"),cnt=document.getElementById("capCountEl");
  if(cnt)cnt.textContent=String(capState.lines.length);
  if(!list)return;
  list.innerHTML="";
  if(!capState.lines.length){
    list.innerHTML='<div style="text-align:center;padding:24px 12px;color:var(--mut);font-size:12.5px">No caption lines yet. Import a video/audio and run AI Auto-Caption, import an SRT/VTT/TXT file, or click <b>Add Line</b>.</div>';
    capSyncTimeUI();return;
  }
  capState.lines.sort(function(a,b){return(+a.start||0)-(+b.start||0)});
  capState.lines.forEach(function(ln,idx){
    var card=document.createElement("div");
    var isCur=capState.curT>=(+ln.start||0)&&capState.curT<(+ln.start||0)+(+ln.dur||0);
    card.className="capLine"+(isCur?" active":"");
    var top=document.createElement("div");top.className="capLineTop";
    var cb=document.createElement("input");cb.type="checkbox";cb.checked=!!capState.selectedIds[ln.id];cb.style.accentColor="#6366f1";
    cb.onchange=function(){if(cb.checked)capState.selectedIds[ln.id]=true;else delete capState.selectedIds[ln.id]};
    var idxBtn=document.createElement("button");idxBtn.type="button";idxBtn.className="btn btn-ghost btn-sm";idxBtn.style.padding="3px 7px";idxBtn.textContent="#"+(idx+1);idxBtn.title="Seek preview here";
    idxBtn.onclick=function(){capSeek(+ln.start||0);renderCapLines()};
    var stInp=document.createElement("input");stInp.type="number";stInp.step="0.1";stInp.min="0";stInp.value=(+ln.start||0).toFixed(1);stInp.className="capNumInp";stInp.title="Start (s)";
    stInp.onchange=function(){ln.start=Math.max(0,+stInp.value||0);capSyncTimeUI()};
    var duInp=document.createElement("input");duInp.type="number";duInp.step="0.1";duInp.min="0.3";duInp.value=(+ln.dur||2).toFixed(1);duInp.className="capNumInp";duInp.title="Duration (s)";
    duInp.onchange=function(){ln.dur=Math.max(0.3,+duInp.value||1);capSyncTimeUI()};
    var spkInp=document.createElement("input");spkInp.type="text";spkInp.value=ln.speaker||"";spkInp.placeholder="Speaker";spkInp.className="capSpkInp";
    spkInp.oninput=function(){ln.speaker=spkInp.value};
    var styBtn=document.createElement("button");styBtn.type="button";styBtn.className="btn btn-ghost btn-sm";styBtn.style.cssText="padding:3px 7px;margin-left:auto"+(ln.styleOverride?";border-color:#818cf8;color:#c7d2fe":"");
    styBtn.innerHTML=icon("sliders",12)+"<span>"+(ln.styleOverride?"Styled":"Style")+"</span>";
    styBtn.onclick=function(){capState.expandedStyleId=capState.expandedStyleId===ln.id?null:ln.id;renderCapLines()};
    var splBtn=document.createElement("button");splBtn.type="button";splBtn.className="btn btn-ghost btn-sm";splBtn.style.padding="3px 6px";splBtn.title="Split line";splBtn.innerHTML=icon("split",12);
    splBtn.onclick=function(){
      var words=String(ln.text||"").trim().split(/\s+/);
      var mid=Math.max(1,Math.floor(words.length/2));
      var half=Math.max(0.5,(+ln.dur||2)/2);
      var p1=words.slice(0,mid).join(" "),p2=words.slice(mid).join(" ")||ln.text;
      ln.text=p1;ln.dur=half;
      capState.lines.splice(idx+1,0,{id:uid(),start:(+ln.start||0)+half,dur:half,text:p2,speaker:ln.speaker||"",styleOverride:ln.styleOverride?Object.assign({},ln.styleOverride):null});
      renderCapLines();
    };
    var delBtn=document.createElement("button");delBtn.type="button";delBtn.className="btn btn-ghost btn-sm";delBtn.style.cssText="padding:3px 6px;color:#fca5a5";delBtn.title="Delete line";delBtn.innerHTML=icon("trash",12);
    delBtn.onclick=function(){capState.lines.splice(idx,1);delete capState.selectedIds[ln.id];renderCapLines()};
    top.appendChild(cb);top.appendChild(idxBtn);top.appendChild(stInp);top.appendChild(duInp);top.appendChild(spkInp);top.appendChild(styBtn);top.appendChild(splBtn);top.appendChild(delBtn);
    card.appendChild(top);

    var txInp=document.createElement("input");txInp.type="text";txInp.className="inp";txInp.style.cssText="padding:7px 9px;font-size:12.5px";txInp.value=ln.text||"";
    txInp.oninput=function(){ln.text=txInp.value;capPaintOverlay()};
    txInp.onfocus=function(){capSeek(+ln.start||0)};
    card.appendChild(txInp);

    if(capState.expandedStyleId===ln.id){
      var eff=capEffectiveStyle(ln);
      var sb=document.createElement("div");sb.className="capLineStyleBox";
      var ensureOvr=function(){if(!ln.styleOverride)ln.styleOverride=Object.assign({},capState.globalStyle);return ln.styleOverride};
      sb.innerHTML='<div><label style="display:block;margin-bottom:3px;color:var(--mut)">Animation</label><select data-k="anim" class="inp" style="padding:5px;font-size:11px"><option value="pop">Pop In</option><option value="fade">Fade</option><option value="slideUp">Slide Up</option><option value="typewriter">Typewriter</option><option value="karaoke">Karaoke Glow</option><option value="bounce">Bounce</option><option value="zoomIn">Zoom In</option><option value="none">None</option></select></div>'
        +'<div><label style="display:block;margin-bottom:3px;color:var(--mut)">Font Size ('+eff.fontSize+'px)</label><input data-k="fontSize" type="range" min="16" max="64" value="'+eff.fontSize+'" style="width:100%" /></div>'
        +'<div><label style="display:block;margin-bottom:3px;color:var(--mut)">Text Color</label><input data-k="color" type="color" value="'+eff.color+'" style="width:100%;height:28px;border-radius:6px" /></div>'
        +'<div><label style="display:block;margin-bottom:3px;color:var(--mut)">Y Position ('+eff.y+'%)</label><input data-k="y" type="range" min="12" max="92" value="'+eff.y+'" style="width:100%" /></div>'
        +'<div style="grid-column:1/-1;display:flex;align-items:center;justify-content:space-between;gap:8px;padding-top:3px"><label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer"><input data-k="uppercase" type="checkbox"'+(eff.uppercase?" checked":"")+' />UPPERCASE</label><button type="button" class="btn btn-ghost btn-sm" data-reset="1" style="padding:3px 8px;font-size:10.5px">Reset to Global</button></div>';
      sb.querySelector('[data-k="anim"]').value=eff.anim||"pop";
      sb.querySelector('[data-k="anim"]').onchange=function(e){ensureOvr().anim=e.target.value;capSeek(+ln.start||0)};
      sb.querySelector('[data-k="fontSize"]').oninput=function(e){ensureOvr().fontSize=+e.target.value;capPaintOverlay()};
      sb.querySelector('[data-k="color"]').oninput=function(e){ensureOvr().color=e.target.value;capPaintOverlay()};
      sb.querySelector('[data-k="y"]').oninput=function(e){ensureOvr().y=+e.target.value;capPaintOverlay()};
      sb.querySelector('[data-k="uppercase"]').onchange=function(e){ensureOvr().uppercase=!!e.target.checked;capPaintOverlay()};
      sb.querySelector('[data-reset="1"]').onclick=function(){ln.styleOverride=null;renderCapLines();capPaintOverlay()};
      card.appendChild(sb);
    }
    list.appendChild(card);
  });
  capSyncTimeUI();
}
function capPullStyleControls(){
  var g=capState.globalStyle;
  g.fontFamily=document.getElementById("capFontEl").value;
  g.anim=document.getElementById("capAnimEl").value;
  g.fontSize=+document.getElementById("capSizeEl").value||30;
  g.y=+document.getElementById("capYEl").value||82;
  g.color=document.getElementById("capColorEl").value||"#ffffff";
  g.bgColor=document.getElementById("capBgEl").value||"#020617";
  g.bgOpacity=+document.getElementById("capBgOpEl").value;
  g.strokeColor=document.getElementById("capStrokeEl").value||"#000000";
  g.bold=!!document.getElementById("capBoldEl").checked;
  g.uppercase=!!document.getElementById("capUpperEl").checked;
  g.shadow=!!document.getElementById("capShadowEl").checked;
  document.getElementById("capSizeVal").textContent=g.fontSize+"px";
  document.getElementById("capYVal").textContent=g.y+"%";
  document.getElementById("capBgOpVal").textContent=g.bgOpacity+"%";
  capPaintOverlay();
}
function capPushStyleControls(){
  var g=capState.globalStyle;
  document.getElementById("capFontEl").value=g.fontFamily;
  document.getElementById("capAnimEl").value=g.anim;
  document.getElementById("capSizeEl").value=String(g.fontSize);
  document.getElementById("capYEl").value=String(g.y);
  document.getElementById("capColorEl").value=g.color;
  document.getElementById("capBgEl").value=g.bgColor;
  document.getElementById("capBgOpEl").value=String(g.bgOpacity);
  document.getElementById("capStrokeEl").value=g.strokeColor;
  document.getElementById("capBoldEl").checked=!!g.bold;
  document.getElementById("capUpperEl").checked=!!g.uppercase;
  document.getElementById("capShadowEl").checked=!!g.shadow;
  document.getElementById("capSizeVal").textContent=g.fontSize+"px";
  document.getElementById("capYVal").textContent=g.y+"%";
  document.getElementById("capBgOpVal").textContent=g.bgOpacity+"%";
  capPaintOverlay();
}
function initCaptionsStudio(){
  if(capState.inited){renderCapLines();return}
  capState.inited=true;
  var langEl=document.getElementById("capLangEl");
  langEl.innerHTML="";
  LANGS.forEach(function(l){var o=document.createElement("option");o.value=l;o.textContent=l;langEl.appendChild(o)});

  document.getElementById("capBackBtn").onclick=function(){capStopPlayback();showAppPage("home")};
  var rTabs=document.querySelectorAll("#capRightTabs .stModeBtn");
  for(var i=0;i<rTabs.length;i++){
    (function(b){b.onclick=function(){
      var t=b.getAttribute("data-ctab");
      for(var j=0;j<rTabs.length;j++)rTabs[j].classList.toggle("active",rTabs[j]===b);
      document.getElementById("capLinesPane").classList.toggle("hidden",t!=="lines");
      document.getElementById("capStylePane").classList.toggle("hidden",t!=="style");
      document.getElementById("capLineTools").classList.toggle("hidden",t!=="lines");
    }})(rTabs[i]);
  }

  var loadMedia=async function(file,kind){
    capStopPlayback();
    if(capState.mediaUrl){try{URL.revokeObjectURL(capState.mediaUrl)}catch(e){}}
    capState.mediaKind=kind;capState.mediaFile=file;capState.mediaName=file.name;
    capState.mediaUrl=URL.createObjectURL(file);
    var v=document.getElementById("capVideoEl"),a=document.getElementById("capAudioEl"),emp=document.getElementById("capStageEmpty");
    if(kind==="video"){
      a.classList.add("hidden");a.src="";
      v.src=capState.mediaUrl;v.classList.remove("hidden");emp.classList.add("hidden");
      v.onloadedmetadata=function(){capState.mediaDur=Math.max(1,v.duration||10);capSyncTimeUI()};
    }else{
      v.classList.add("hidden");v.src="";
      a.src=capState.mediaUrl;emp.classList.remove("hidden");
      document.getElementById("capMediaTitleEl").textContent="Audio Loaded: "+file.name;
      document.getElementById("capMediaMetaEl").textContent="Click 'AI Auto-Caption / Transcribe' to transcribe speech & generate timed lines";
      a.onloadedmetadata=function(){capState.mediaDur=Math.max(1,a.duration||10);capSyncTimeUI()};
    }
    capSetStatus("Loaded "+file.name,false);
    capSeek(0);
  };

  document.getElementById("capImportVideoBtn").onclick=function(){document.getElementById("capVideoFileEl").click()};
  document.getElementById("capImportAudioBtn").onclick=function(){document.getElementById("capAudioFileEl").click()};
  document.getElementById("capImportTextBtn").onclick=function(){document.getElementById("capTextFileEl").click()};
  document.getElementById("capVideoFileEl").onchange=function(e){var f=e.target.files&&e.target.files[0];if(f)loadMedia(f,"video");e.target.value=""};
  document.getElementById("capAudioFileEl").onchange=function(e){var f=e.target.files&&e.target.files[0];if(f)loadMedia(f,"audio");e.target.value=""};
  document.getElementById("capTextFileEl").onchange=async function(e){
    var f=e.target.files&&e.target.files[0];if(!f)return;e.target.value="";
    try{
      var txt=await f.text();
      document.getElementById("capScriptEl").value=txt;
      var ext=(f.name.split(".").pop()||"").toLowerCase();
      var parsed=capParseSubtitleFile(txt,ext);
      if(parsed.length){
        capState.lines=parsed;renderCapLines();
        capSetStatus("Imported "+parsed.length+" timed lines from "+f.name,false);
        toast("Imported "+parsed.length+" caption lines");
      }else{
        capSetStatus("Loaded "+f.name+" into Script Editor — click 'AI Time & Format Text'",false);
        toast("Text loaded — click AI Time & Format Text or Split Lines Manually");
      }
    }catch(err){toast("Could not read file")}
  };

  document.getElementById("capRunAiBtn").onclick=async function(){
    var lang=document.getElementById("capLangEl").value;
    if(capState.mediaFile){
      capSetStatus("Uploading & transcribing "+capState.mediaName+"...",true);
      try{
        var tempId=uid();
        await MediaDB.put(tempId,capState.mediaFile);
        var m={id:tempId,kind:capState.mediaKind,name:capState.mediaName,mime:capState.mediaFile.type||(capState.mediaKind==="audio"?"audio/mpeg":"video/mp4"),size:capState.mediaFile.size,dur:capState.mediaDur};
        var res=await AI.transcribeMedia(m,lang,function(st){capSetStatus(st,true)});
        try{await MediaDB.del(tempId)}catch(e){}
        var segs=(res&&res.segments)||[];
        if(res&&(res.translatedText||res.fullTranscript)){
          document.getElementById("capScriptEl").value=res.translatedText||res.fullTranscript;
        }
        capState.lines=segs.map(function(s){return{id:uid(),start:Math.max(0,+s.start||0),dur:Math.max(0.6,+s.dur||2.4),text:String(s.text||""),speaker:s.speaker||"",styleOverride:null}});
        renderCapLines();
        capSetStatus("Transcribed "+capState.lines.length+" lines ("+(res.detectedLanguage||"Detected")+")",false);
        toast("Generated "+capState.lines.length+" timed captions");
      }catch(err){capSetStatus("Error: "+(err&&err.message?err.message:"failed"),false);toast("Transcription failed: "+(err&&err.message?err.message:"error"))}
      return;
    }
    var script=(document.getElementById("capScriptEl").value||"").trim();
    if(script){document.getElementById("capAiTextBtn").click();return}
    toast("Import a video, audio file, or enter/import text first");
  };

  document.getElementById("capAiTextBtn").onclick=async function(){
    var txt=(document.getElementById("capScriptEl").value||"").trim();
    if(!txt){toast("Paste or import text first");return}
    var lang=document.getElementById("capLangEl").value;
    var dir=(document.getElementById("capAiDirEl").value||"").trim();
    capSetStatus("AI is timing & formatting your text...",true);
    try{
      var res=await AI.captionsFromText(txt,lang,capState.mediaFile?capState.mediaDur:undefined,dir);
      var segs=(res&&res.segments)||[];
      capState.lines=segs.map(function(s){return{id:uid(),start:Math.max(0,+s.start||0),dur:Math.max(0.6,+s.dur||2.4),text:String(s.text||""),speaker:s.speaker||"",styleOverride:null}});
      renderCapLines();
      capSetStatus("AI formatted "+capState.lines.length+" timed caption lines",false);
      toast("AI generated "+capState.lines.length+" caption lines");
    }catch(err){capSetStatus("Error: "+(err&&err.message?err.message:"failed"),false);toast("AI captioning failed: "+(err&&err.message?err.message:"error"))}
  };

  document.getElementById("capSyncTextBtn").onclick=function(){
    var txt=(document.getElementById("capScriptEl").value||"").trim();
    if(!txt){toast("Enter text first");return}
    var rawLines=txt.split(/\n+|(?<=[.!?])\s+/).map(function(x){return x.trim()}).filter(Boolean);
    var tot=capState.mediaFile&&capState.mediaDur>2?capState.mediaDur:rawLines.length*2.4;
    var step=tot/Math.max(1,rawLines.length);
    capState.lines=rawLines.map(function(t,idx){return{id:uid(),start:+(idx*step).toFixed(2),dur:+Math.max(0.8,step).toFixed(2),text:t,speaker:"",styleOverride:null}});
    renderCapLines();toast("Split into "+capState.lines.length+" lines");
  };

  document.getElementById("capCopyTxBtn").onclick=function(){
    var txt=(document.getElementById("capScriptEl").value||"").trim()||capState.lines.map(function(l){return l.text}).join("\n");
    if(txt)copyText(txt);else toast("Nothing to copy");
  };
  document.getElementById("capDlTxBtn").onclick=function(){
    var txt=(document.getElementById("capScriptEl").value||"").trim()||capState.lines.map(function(l){return l.text}).join("\n");
    if(!txt){toast("Nothing to export");return}
    var bl=new Blob([txt],{type:"text/plain"});var u=URL.createObjectURL(bl);var a=document.createElement("a");a.href=u;a.download="transcript.txt";a.click();setTimeout(function(){URL.revokeObjectURL(u)},1000);
  };

  document.getElementById("capPlayBtn").onclick=function(){
    if(capState.playing){capStopPlayback();return}
    capState.playing=true;
    document.getElementById("capPlayBtn").innerHTML=icon("pause",16);
    var v=document.getElementById("capVideoEl"),a=document.getElementById("capAudioEl");
    if(capState.curT>=capTotalDur()-0.1)capSeek(0);
    if(capState.mediaKind==="video"&&v){try{v.currentTime=capState.curT;v.play().catch(function(){})}catch(e){}}
    if(capState.mediaKind==="audio"&&a){try{a.currentTime=capState.curT;a.play().catch(function(){})}catch(e){}}
    capState.lastTs=performance.now();
    var step=function(ts){
      if(!capState.playing)return;
      var dt=(ts-capState.lastTs)/1000;capState.lastTs=ts;
      if(capState.mediaKind==="video"&&v&&!v.paused)capState.curT=v.currentTime;
      else if(capState.mediaKind==="audio"&&a&&!a.paused)capState.curT=a.currentTime;
      else capState.curT+=dt;
      if(capState.curT>=capTotalDur()){capState.curT=capTotalDur();capSyncTimeUI();capStopPlayback();return}
      capSyncTimeUI();
      capState.rafId=requestAnimationFrame(step);
    };
    capState.rafId=requestAnimationFrame(step);
  };
  document.getElementById("capScrubEl").oninput=function(e){capSeek(+e.target.value||0)};

  document.getElementById("capAddLineBtn").onclick=function(){
    var last=capState.lines[capState.lines.length-1];
    var st=last?((+last.start||0)+(+last.dur||2)):0;
    capState.lines.push({id:uid(),start:+st.toFixed(2),dur:2.4,text:"New caption line",speaker:"",styleOverride:null});
    renderCapLines();capSeek(st);
  };
  document.getElementById("capSelectAllBtn").onclick=function(){
    var allSel=capState.lines.length>0&&capState.lines.every(function(l){return!!capState.selectedIds[l.id]});
    capState.selectedIds={};
    if(!allSel)capState.lines.forEach(function(l){capState.selectedIds[l.id]=true});
    renderCapLines();
  };

  ["capFontEl","capAnimEl","capSizeEl","capYEl","capColorEl","capBgEl","capBgOpEl","capStrokeEl","capBoldEl","capUpperEl","capShadowEl"].forEach(function(id){
    var el=document.getElementById(id);if(!el)return;
    el.addEventListener("input",capPullStyleControls);el.addEventListener("change",capPullStyleControls);
  });
  var presets={
    hormozi:{fontFamily:"Impact, 'Arial Black', sans-serif",fontSize:40,color:"#facc15",bgColor:"#000000",bgOpacity:0,strokeColor:"#000000",y:76,bold:true,uppercase:true,shadow:true,anim:"pop"},
    cinematic:{fontFamily:"Georgia, 'Times New Roman', serif",fontSize:26,color:"#f8fafc",bgColor:"#020617",bgOpacity:0,strokeColor:"#000000",y:86,bold:false,uppercase:false,shadow:true,anim:"fade"},
    karaoke:{fontFamily:"Inter, system-ui, sans-serif",fontSize:34,color:"#c4b5fd",bgColor:"#0f172a",bgOpacity:55,strokeColor:"#312e81",y:80,bold:true,uppercase:true,shadow:true,anim:"karaoke"},
    news:{fontFamily:"Inter, system-ui, sans-serif",fontSize:26,color:"#ffffff",bgColor:"#dc2626",bgOpacity:92,strokeColor:"#000000",y:88,bold:true,uppercase:true,shadow:false,anim:"slideUp"},
    box:{fontFamily:"Inter, system-ui, sans-serif",fontSize:28,color:"#ffffff",bgColor:"#020617",bgOpacity:78,strokeColor:"#000000",y:82,bold:true,uppercase:false,shadow:true,anim:"fade"}
  };
  var pBtns=document.querySelectorAll("#capPresetRow .capPresetBtn");
  for(var pi=0;pi<pBtns.length;pi++){
    (function(b){b.onclick=function(){
      var k=b.getAttribute("data-cpreset");if(!presets[k])return;
      capState.globalStyle=Object.assign({},presets[k]);
      capPushStyleControls();toast("Applied "+b.textContent+" preset");
    }})(pBtns[pi]);
  }
  document.getElementById("capApplyAllBtn").onclick=function(){
    capPullStyleControls();
    capState.lines.forEach(function(l){l.styleOverride=null});
    renderCapLines();toast("Applied styling & animation to all "+capState.lines.length+" lines");
  };
  document.getElementById("capApplySelBtn").onclick=function(){
    capPullStyleControls();
    var count=0;
    capState.lines.forEach(function(l){if(capState.selectedIds[l.id]){l.styleOverride=Object.assign({},capState.globalStyle);count++}});
    if(!count){toast("Check one or more caption lines first");return}
    renderCapLines();toast("Applied group style to "+count+" selected line"+(count>1?"s":""));
  };

  var exportSubs=function(vtt){
    if(!capState.lines.length){toast("No caption lines to export");return}
    var out=vtt?"WEBVTT\n\n":"";
    capState.lines.forEach(function(l,idx){
      if(!vtt)out+=(idx+1)+"\n";
      out+=capFmtTs(l.start,vtt)+" --> "+capFmtTs((+l.start||0)+(+l.dur||2),vtt)+"\n"+(l.speaker?l.speaker+": ":"")+l.text+"\n\n";
    });
    var bl=new Blob([out],{type:vtt?"text/vtt":"application/x-subrip"});
    var u=URL.createObjectURL(bl);var a=document.createElement("a");a.href=u;a.download=vtt?"captions.vtt":"captions.srt";a.click();
    setTimeout(function(){URL.revokeObjectURL(u)},1000);
  };
  document.getElementById("capExpSrtBtn").onclick=function(){exportSubs(false)};
  document.getElementById("capExpVttBtn").onclick=function(){exportSubs(true)};

  document.getElementById("capSendWsBtn").onclick=async function(){
    if(!capState.lines.length&&!capState.mediaFile){toast("Import media or add caption lines first");return}
    capStopPlayback();
    var p=mkProject(capState.mediaName?("Captioned · "+capState.mediaName.slice(0,26)):"Captioned Project",DB.filter||"General");
    DB.projects.unshift(p);save();renderProjects();
    openProject(p.id);switchPane("editor");
    if(capState.mediaFile){
      var mid=uid();
      var bu="";
      try{bu=URL.createObjectURL(capState.mediaFile);MEDIA_URLS[mid]=bu}catch(e){}
      try{await MediaDB.put(mid,capState.mediaFile)}catch(e){}
      var meta={dur:capState.mediaDur,thumbUrl:""};
      try{meta=await probeMediaMeta(bu,capState.mediaKind)}catch(e){}
      var mObj={id:mid,kind:capState.mediaKind,name:capState.mediaName,size:capState.mediaFile.size,mime:capState.mediaFile.type||(capState.mediaKind==="audio"?"audio/mpeg":"video/mp4"),dur:meta.dur||capState.mediaDur,thumbUrl:meta.thumbUrl||"",dataUrl:""};
      p.media.push(mObj);
      addLayerFromMedia(mid,{start:0,x:50,y:50});
    }
    var E=ed();
    capState.lines.forEach(function(l){
      var st=capEffectiveStyle(l);
      E.clips.push(normLayer({
        id:uid(),kind:"text",src:"",name:l.speaker||"caption",
        start:Math.max(0,+l.start||0),dur:Math.max(0.5,+l.dur||2.4),
        text:String(l.text||""),x:50,y:+st.y||82,scale:100,
        fontSize:+st.fontSize||30,fontFamily:st.fontFamily,color:st.color,
        textBg:capHexToRgba(st.bgColor,st.bgOpacity),strokeColor:st.strokeColor,
        bold:st.bold,uppercase:st.uppercase,textShadow:st.shadow,anim:st.anim
      }));
    });
    p.updated=now();save();renderEditor();
    toast("Opened "+capState.lines.length+" styled captions in Video Workspace");
  };
  capPushStyleControls();
  renderCapLines();
}
function bellMenu(anchor){var dayAgo=now()-86400000;var fresh=DB.projects.filter(function(p){return!p.trashed&&(p.updated||0)>=dayAgo}).slice(0,8);var items=fresh.map(function(p){return{icon:"chat",label:(p.name||"Untitled").slice(0,28),onClick:function(){openProject(p.id)}}});if(!items.length)items.push({icon:"check",label:"Nothing new today",onClick:function(){}});var trashN=DB.projects.filter(function(p){return p.trashed}).length;if(trashN)items.push({icon:"trash",label:"Trash ("+trashN+")",onClick:function(){showAppPage("trash")}});openMenu(anchor,[{head:"Updates"},{items:items}])}
function syncFilterBtn(){var el=document.getElementById("filterCountEl");if(!el)return;var parts=[];if(DB.filter)parts.push(DB.filter);if(DB.sort&&DB.sort!=="recent")parts.push(DB.sort);el.innerHTML=parts.length?'<span class="countBadge">'+esc(parts.join(" · "))+"</span>":""}
function openFilterModal(){
 var w=document.createElement("div");
 var fh=document.createElement("div");fh.style.cssText="font-size:12px;font-weight:800;color:var(--mut);margin-bottom:8px";fh.textContent="FOLDER";w.appendChild(fh);
 var fg=document.createElement("div");fg.className="folderGrid";var selF=DB.filter||"";
 var mkF=function(val,label,count){var b=document.createElement("button");b.className="folderOpt"+(selF===val?" selected":"");b.innerHTML=icon("folder",16)+"<span>"+esc(label)+(count!=null?' <small style="color:var(--mut)">· '+count+"</small>":"")+"</span>";b.onclick=function(){selF=val;Array.prototype.forEach.call(fg.children,function(x){x.classList.remove("selected")});b.classList.add("selected")};fg.appendChild(b)};
 mkF("","All",DB.projects.filter(function(p){return!p.trashed}).length);
 folders().forEach(function(f){mkF(f,f,DB.projects.filter(function(p){return!p.trashed&&(p.folder||"General")===f}).length)});
 w.appendChild(fg);
 var sh=document.createElement("div");sh.style.cssText="font-size:12px;font-weight:800;color:var(--mut);margin:12px 0 8px";sh.textContent="SORT";w.appendChild(sh);
 var sr=document.createElement("div");sr.className="sortRow";var selS=DB.sort||"recent";
 [["recent","Recent"],["name","Name"],["messages","Most chat"]].forEach(function(o){var b=document.createElement("button");b.className="sortPill"+(selS===o[0]?" selected":"");b.textContent=o[1];b.onclick=function(){selS=o[0];Array.prototype.forEach.call(sr.children,function(x){x.classList.remove("selected")});b.classList.add("selected")};sr.appendChild(b)});
 w.appendChild(sr);
 openModal({title:"Filters",body:w,actions:[{label:"Reset",onClick:function(){DB.filter="";DB.sort="recent";save();renderProjects()}},{label:"Apply",kind:"btn-primary",icon:"check",onClick:function(){DB.filter=selF;DB.sort=selS;save();renderProjects()}}]});}
/* new project with designed folder picker */
async function newProject(){
 var w=document.createElement("div");
 var nameI=textInput("Untitled video "+(DB.projects.filter(function(p){return!p.trashed}).length+1),"Project name");w.appendChild(field("Project name",nameI));
 var fl=document.createElement("div");fl.style.cssText="font-size:12px;font-weight:700;color:var(--mut);margin-bottom:6px";fl.textContent="FOLDER";w.appendChild(fl);
 var fg=document.createElement("div");fg.className="folderGrid";var sel=folders()[0]||"General";
 folders().forEach(function(f){var b=document.createElement("button");b.className="folderOpt"+(sel===f?" selected":"");b.innerHTML=icon("folder",16)+"<span>"+esc(f)+"</span>";b.onclick=function(){sel=f;Array.prototype.forEach.call(fg.children,function(x){x.classList.remove("selected")});b.classList.add("selected")};fg.appendChild(b)});
 w.appendChild(fg);
 var nf=document.createElement("div");nf.style.cssText="display:flex;gap:8px;margin-top:8px";var ni=textInput("","New folder...");ni.style.flex="1";var nb=document.createElement("button");nb.className="btn btn-ghost btn-sm";nb.textContent="Add";nb.onclick=function(){var v=ni.value.trim();if(!v)return;if(folders().indexOf(v)<0)DB.folders.push(v);sel=v;save();closeModal();newProject()};nf.appendChild(ni);nf.appendChild(nb);w.appendChild(nf);
 openModal({title:"New project",noX:true,body:w,actions:[{label:"Cancel"},{label:"Create",kind:"btn-primary",icon:"plus",onClick:function(){var p=mkProject((nameI.value||"Untitled").trim()||"Untitled",sel||"General");DB.projects.unshift(p);save();renderProjects();openProject(p.id)}}]});
}
async function renameProject(p){var v=await askText("Rename project","Name",p.name||"","Rename");if(v==null)return;p.name=v.trim()||p.name;p.updated=now();save();renderProjects();if(activeId===p.id)renderWS()}
/* trash full page */
function renderTrash(){var q=(trashQuery||"").toLowerCase();var arr=DB.projects.filter(function(p){return!!p.trashed});if(q)arr=arr.filter(function(p){return(p.name||"").toLowerCase().indexOf(q)>=0});arr.sort(function(a,b){return(b.updated||0)-(a.updated||0)});document.getElementById("trashSubEl").textContent=arr.length+" deleted project(s). Separate from Home — restore or delete forever.";var L=document.getElementById("trashListEl");L.innerHTML="";if(!arr.length){L.innerHTML='<div class="empty">Trash is empty.</div>';return}arr.forEach(function(p){var d=document.createElement("div");d.className="trashCard";var th=document.createElement("div");th.className="trashThumb";var fi=(p.media||[]).filter(function(m){return(m.kind==="image"||m.kind==="video")&&mediaThumb(m)})[0];if(fi){var im=document.createElement("img");im.src=mediaThumb(fi);th.appendChild(im)}d.appendChild(th);var mid=document.createElement("div");mid.style.flex="1";mid.style.minWidth="0";var n=document.createElement("b");n.style.fontSize="14px";n.textContent=p.name||"Untitled";mid.appendChild(n);var m=document.createElement("div");m.style.cssText="color:var(--mut);font-size:12px;margin-top:3px";m.textContent=(p.folder||"General")+" · "+(p.messages||[]).length+" msgs · "+new Date(p.updated||now()).toLocaleDateString();mid.appendChild(m);d.appendChild(mid);var rs=document.createElement("button");rs.className="btn btn-ghost btn-sm";rs.innerHTML=icon("back",14)+"Restore";rs.onclick=function(){p.trashed=false;save();renderTrash()};d.appendChild(rs);var del=document.createElement("button");del.className="btn btn-danger btn-sm";del.innerHTML=icon("trash",14)+"Delete";del.onclick=async function(){if(await askConfirm("Delete forever?","Permanently remove this project.","Delete")){var rem=collectProjectMediaIds(p);DB.projects=DB.projects.filter(function(x){return x.id!==p.id});save();cleanupUnusedMediaBlobs(rem);renderTrash()}};d.appendChild(del);L.appendChild(d)})}
/* AI full page */
function fillSelect(sel,items,cur){if(!sel)return;sel.innerHTML="";items.forEach(function(it){var val=Array.isArray(it)?it[0]:it,lbl=Array.isArray(it)?it[1]:it;var o=document.createElement("option");o.value=val;o.textContent=lbl;if(val===cur)o.selected=true;sel.appendChild(o)})}
function modelGrid(el,cur,onPick){el.innerHTML="";MODELS.forEach(function(m){var b=document.createElement("button");b.className="modelCard"+(cur===m[0]?" selected":"");b.innerHTML="<b>"+esc(m[0])+"</b><span>"+esc(m[1])+"</span>";b.onclick=function(){onPick(m[0]);modelGrid(el,m[0],onPick)};el.appendChild(b)})}
function modelLabel(list,val){for(var i=0;i<list.length;i++){var _v=Array.isArray(list[i])?list[i][0]:list[i];if(_v===val)return Array.isArray(list[i])?list[i][1]:String(list[i])}return String(val)}
function buildCustomDropdown(mount,items,cur,onChange){if(!mount)return{set:function(){},get:function(){return cur}};mount.className="cdrop";mount.innerHTML="";var btn=document.createElement("button");btn.type="button";btn.className="cdropBtn";var pick=cur;function paint(){var lbl=modelLabel(items,pick);var parts=String(lbl).split("\u00b7");btn.innerHTML="";var tx=document.createElement("span");tx.className="lbl";tx.textContent=parts[0].trim();btn.appendChild(tx);if(parts[1]){var sb=document.createElement("span");sb.className="sub";sb.textContent=parts.slice(1).join("\u00b7").trim();btn.appendChild(sb)}var ch=document.createElement("span");ch.style.cssText="color:#a5b4fc;font-size:12px;font-weight:900";ch.textContent="\u25be";btn.appendChild(ch)}paint();var menu=null;function close(){if(menu&&menu.parentNode)menu.parentNode.removeChild(menu);menu=null;try{document.removeEventListener("pointerdown",outside)}catch(e){}}function outside(e){if(menu&&!mount.contains(e.target))close()}btn.onclick=function(e){e.stopPropagation();if(menu){close();return}menu=document.createElement("div");menu.className="cdropMenu";items.forEach(function(it){var _v=Array.isArray(it)?it[0]:it;var b=document.createElement("button");b.type="button";b.className="cdropItem"+(_v===pick?" sel":"");var main=String(modelLabel(items,_v)).split("\u00b7");var wrap=document.createElement("span");wrap.style.cssText="flex:1;min-width:0";var t1=document.createElement("span");t1.textContent=main[0].trim();wrap.appendChild(t1);if(main[1]){var sm=document.createElement("small");sm.textContent=main.slice(1).join("\u00b7").trim();wrap.appendChild(sm)}b.appendChild(wrap);if(_v===pick){var tk=document.createElement("span");tk.className="tick";tk.textContent="\u2713";b.appendChild(tk)}b.onclick=function(){pick=_v;paint();close();onChange(_v)};menu.appendChild(b)});mount.appendChild(menu);document.addEventListener("pointerdown",outside)};mount.appendChild(btn);return{set:function(v){pick=v;paint()},get:function(){return pick}}}
async function checkGeminiStatus(box,modelVal){try{if(!box)return false;var srv=false;try{srv=await AI.hasServer()}catch(e){}var key=geminiApiKey();var mdl=resolveModelVal(modelVal||((DB&&DB.global&&DB.global.model)||"default"),DEFAULT_TEXT_MODEL);if(srv&&!key){box.className="apiBadge ok";box.innerHTML='<span class="dot"></span><span><b>Gemini Generative API Connected</b> \u00b7 Server mode<small>Backend /api/health reachable \u2014 requests stream securely server-side. Default: '+esc(mdl)+".</small></span>";return true}box.className="apiBadge checking";box.innerHTML='<span class="dot"></span><span><b>Checking Gemini connection\u2026</b><small>GET v1beta/models/'+esc(mdl)+(key?" with your key\u2026":" keyless (Canvas mode)\u2026")+"</small></span>";var ctrl=typeof AbortController!=="undefined"?new AbortController():null;var tm=ctrl?setTimeout(function(){try{ctrl.abort()}catch(e){}},9000):0;try{var r=await fetch("https://generativelanguage.googleapis.com/v1beta/models/"+encodeURIComponent(mdl)+"?key="+encodeURIComponent(key||""),{signal:ctrl?ctrl.signal:undefined});if(tm)clearTimeout(tm);if(r.ok){box.className="apiBadge ok";var srcLbl=key?("Key verified ("+esc(geminiKeySource())+")"):"Canvas keyless mode (empty key)";box.innerHTML='<span class="dot"></span><span><b>Gemini Generative API Connected</b> \u00b7 '+srcLbl+"<small>Model "+esc(mdl)+" answered the Generative API URL.</small></span>";return true}var txt="";try{txt=await r.text()}catch(e){}var msg="HTTP "+r.status;try{var jj=JSON.parse(txt);if(jj&&jj.error&&jj.error.message)msg=jj.error.message.slice(0,150)}catch(e2){if(txt)msg=txt.slice(0,150)}if(!key){box.className="apiBadge bad";box.innerHTML='<span class="dot"></span><span><b>Canvas keyless check failed</b><small>'+esc(msg)+" — in Canvas this URL works keyless; outside Canvas paste a key above.</small></span>"}else{box.className="apiBadge bad";box.innerHTML='<span class="dot"></span><span><b>Gemini API not reachable</b><small>'+esc(msg)+" \u00b7 Check key + model name.</small></span>"}return false}catch(fe){if(tm)clearTimeout(tm);var em=(fe&&fe.name==="AbortError")?"Timed out after 9s":((fe&&fe.message)||"Network error");box.className="apiBadge bad";box.innerHTML='<span class="dot"></span><span><b>Gemini API not reachable</b><small>'+esc(em)+"</small></span>";return false}}catch(e){return false}}
function renderAIPage(){
  var g=DB.global||defaultGlobal();
  modelGrid(document.getElementById("globalModelGrid"),g.model||"default",function(v){DB.global.model=v;save();var _st=document.getElementById("globalApiStatusEl");if(_st)checkGeminiStatus(_st,v)});
  var keyEl=document.getElementById("globalApiKeyEl");
  if(keyEl&&!keyEl.dataset.wired){keyEl.dataset.wired="1";keyEl.value=geminiApiKey()||"";var deb=null;keyEl.addEventListener("input",function(){clearTimeout(deb);deb=setTimeout(function(){setGeminiApiKey(keyEl.value);var _s2=document.getElementById("globalApiStatusEl");if(_s2)checkGeminiStatus(_s2,DB.global.model)},450)})}
  else if(keyEl&&document.activeElement!==keyEl)keyEl.value=geminiApiKey()||"";
  var tg=document.getElementById("globalApiKeyToggle");if(tg&&!tg.dataset.wired){tg.dataset.wired="1";tg.onclick=function(){var k=document.getElementById("globalApiKeyEl");if(!k)return;k.type=(k.type==="password")?"text":"password";tg.textContent=(k.type==="password")?"Show":"Hide"}};
  var cl=document.getElementById("globalApiKeyClear");if(cl&&!cl.dataset.wired){cl.dataset.wired="1";cl.onclick=function(){setGeminiApiKey("");var k=document.getElementById("globalApiKeyEl");if(k)k.value="";var _s3=document.getElementById("globalApiStatusEl");if(_s3)checkGeminiStatus(_s3,DB.global.model);toast("API key cleared")}};
  buildCustomDropdown(document.getElementById("globalImageModelDrop"),IMAGE_MODELS,g.imageModel||"default",function(v){DB.global.imageModel=v;var h=document.getElementById("globalImageModelEl");if(h)h.value=v;save()});
  var h1=document.getElementById("globalImageModelEl");if(h1)h1.value=g.imageModel||"default";
  buildCustomDropdown(document.getElementById("globalTtsModelDrop"),TTS_MODELS,g.ttsModel||"default",function(v){DB.global.ttsModel=v;var h=document.getElementById("globalTtsModelEl");if(h)h.value=v;save()});
  var h2=document.getElementById("globalTtsModelEl");if(h2)h2.value=g.ttsModel||"default";
  buildCustomDropdown(document.getElementById("globalVoiceDrop"),VOICES,g.voice||"default",function(v){DB.global.voice=v;var h=document.getElementById("globalVoiceEl");if(h)h.value=v;save()});
  var h3=document.getElementById("globalVoiceEl");if(h3)h3.value=g.voice||"default";
  document.getElementById("globalTokensEl").value=g.tokens||4096;
  document.getElementById("globalTokensVal").textContent=g.tokens||4096;
  document.getElementById("globalTempEl").value=g.temp==null?0.7:g.temp;
  document.getElementById("globalTempVal").textContent=g.temp==null?0.7:g.temp;
  document.getElementById("globalSystemEl").value=g.system||"";
  var gc=document.getElementById("globalConfirmEl");if(gc)gc.checked=!!g.confirmManual;
  var st0=document.getElementById("globalApiStatusEl");if(st0)checkGeminiStatus(st0,g.model||"default");
  try{
    if(typeof Cloud!=="undefined"&&Cloud){
      Cloud.refreshUI();
      var csb=document.getElementById("cloudSaveBtn");
      if(csb&&!csb.dataset.wired){csb.dataset.wired="1";csb.onclick=function(){var ce=document.getElementById("cloudCfgEl");Cloud.saveConfig(ce?ce.value:"");toast("Firebase config saved — connecting…");Cloud.syncNow()}}
      var cpb=document.getElementById("cloudProfileBtn");
      if(cpb&&!cpb.dataset.wired){cpb.dataset.wired="1";cpb.onclick=function(){openProfile()}}
      var csy=document.getElementById("cloudSyncBtn");
      if(csy&&!csy.dataset.wired){csy.dataset.wired="1";csy.onclick=function(){Cloud.syncNow()}}
      var ccl=document.getElementById("cloudClearBtn");
      if(ccl&&!ccl.dataset.wired){ccl.dataset.wired="1";ccl.onclick=async function(){if(await askConfirm("Disconnect cloud?","Removes the Firebase config from this browser. Cloud data stays in your Firebase project.","Disconnect")){Cloud.saveConfig("");var ce2=document.getElementById("cloudCfgEl");if(ce2)ce2.value="";Cloud.refreshUI();toast("Cloud disconnected")}}}
    }
  }catch(e){}
}
/* workspace */
var homeViewEl=document.getElementById("homeViewEl"),workspaceViewEl=document.getElementById("workspaceViewEl"),messagesEl=document.getElementById("messagesEl"),chatInputEl=document.getElementById("chatInputEl"),stagingEl=document.getElementById("stagingEl"),fileInputEl=document.getElementById("fileInputEl"),aiStatusEl=document.getElementById("aiStatusEl"),chatSettingsPopEl=document.getElementById("chatSettingsPopEl");
/* AI panel buttons -> chat tool chip: tapping AI Voice / AI Frame / AI Image / AI Captions in any editor panel puts a small label above the chat input; the user's next chat message goes to the AI Director with that tool as context. Everything is free — no Pro labels anywhere. */
var pendingAiTool=null;
var AI_TOOL_DEFS={
voiceover:{label:"AI Voice",icon:"mic",tool:"generate_voice",what:"Use the AI Voice tool: generate a voiceover from the user's description below and add it to the timeline with generate_voice. The description may give the exact script to speak, a topic to narrate, and/or a voice/style (warm, excited, documentary, a named voice, {emotion} tags). If only a topic/style is given, write suitable narration yourself first, then generate the voice."},
ai_frame:{label:"AI Frame",icon:"image",tool:"generate_image",what:"Use the AI Frame tool: generate an image from the user's description below and add it to the timeline as a new frame/b-roll clip at the playhead with generate_image (match the project aspect ratio; if a clip is selected in the timeline state, match its style/subject)."},
ai_image:{label:"AI Image",icon:"spark",tool:"generate_image",what:"Use the AI Image tool: generate an image from the user's description below and add it to the timeline as an overlay layer with generate_image (match the project aspect ratio; if a clip is selected in the timeline state, match its style/subject)."},
ai_captions:{label:"AI Captions",icon:"spark",tool:"transcribe_or_translate_media / generate_captions",what:"Use the AI Captions tool: if the user describes speech/dialogue in the project (or asks to transcribe/subtitle the video), transcribe the project's main video/audio into timed captions with transcribe_or_translate_media and add them to the text track; if the user gives a script/topic instead, write timed caption lines with generate_captions and add them to the text track. Honor any language named in the description."}
};
function aiToolDefFor(subId,parentTool,labelHint,iconHint){
  if(subId==="voiceover")return Object.assign({id:"voiceover",parent:parentTool||"audio"},AI_TOOL_DEFS.voiceover);
  if(subId==="ai_captions")return Object.assign({id:"ai_captions",parent:parentTool||"captions"},AI_TOOL_DEFS.ai_captions);
  if(subId==="ai_frame"){
    var isOv=(parentTool==="overlay");
    var d=Object.assign({id:"ai_frame",parent:parentTool||(isOv?"overlay":"effects")},isOv?AI_TOOL_DEFS.ai_image:AI_TOOL_DEFS.ai_frame);
    if(labelHint)d.label=labelHint;
    if(iconHint)d.icon=iconHint;
    return d;
  }
  return null;
}
function ensureAiToolChipEl(){
  var el=document.getElementById("aiToolChipEl");
  if(el)return el;
  var bar=document.getElementById("inputBarEl");
  if(!bar||!chatInputEl)return null;
  el=document.createElement("div");el.id="aiToolChipEl";el.className="aiToolChip hidden";
  bar.insertBefore(el,chatInputEl);
  return el;
}
var CHAT_INPUT_PLACEHOLDER_DEFAULT=null;
function renderAiToolChip(){
  var el=ensureAiToolChipEl();if(!el)return;
  if(!pendingAiTool){el.classList.add("hidden");el.innerHTML="";if(CHAT_INPUT_PLACEHOLDER_DEFAULT!=null)chatInputEl.placeholder=CHAT_INPUT_PLACEHOLDER_DEFAULT;return}
  if(CHAT_INPUT_PLACEHOLDER_DEFAULT==null)CHAT_INPUT_PLACEHOLDER_DEFAULT=chatInputEl.placeholder;
  el.classList.remove("hidden");el.innerHTML="";
  var ic=document.createElement("span");ic.innerHTML=icon(pendingAiTool.icon||"spark",13);el.appendChild(ic);
  var lb=document.createElement("span");lb.textContent=pendingAiTool.label;el.appendChild(lb);
  var ht=document.createElement("span");ht.className="aiToolChipHint";ht.textContent="— describe";el.appendChild(ht);
  var x=document.createElement("button");x.type="button";x.className="aiToolChipX";x.title="Remove "+pendingAiTool.label;x.setAttribute("aria-label","Remove "+pendingAiTool.label);x.textContent="×";
  x.onclick=function(){clearPendingAiTool(false);try{chatInputEl.focus()}catch(e){}};
  el.appendChild(x);
  chatInputEl.placeholder="Describe what you want "+pendingAiTool.label+" to do… (Ctrl+Enter)";
}
function setPendingAiTool(def){
  pendingAiTool=def;renderAiToolChip();
  try{if(window.innerWidth<1000)switchPane("chat")}catch(e){}
  setTimeout(function(){try{chatInputEl.focus()}catch(e){}},30);
}
function clearPendingAiTool(restoreFocus){
  pendingAiTool=null;renderAiToolChip();
  if(restoreFocus)try{chatInputEl.focus()}catch(e){}
}
try{ensureAiToolChipEl()}catch(e){}
function openProject(id){closeModal();closeMenu();edStop();teardownStageMedia();clipStopPlayback();activeId=id;var p=active();if(!p)return;DB.lastProjectId=p.id;save();document.body.classList.remove("in-clipper");document.body.classList.add("in-workspace");homeViewEl.classList.add("hidden");workspaceViewEl.classList.remove("hidden");document.getElementById("mobileTabsEl").classList.add("hidden");document.getElementById("wsMobileTabsEl").classList.remove("hidden");staging=[];clearPendingAiTool(false);renderWS();switchPane("chat");applyChatW();hydrateProjectMedia(p).then(function(ch){if(ch&&activeId===p.id){buildStage();paintStage();renderTimeline();if(edActiveSub)renderToolOverlay()}});resumePendingJobs(p)}
function goHomeAll2(){edStop();teardownStageMedia();closeMenu();activeId=null;DB.lastProjectId=null;save();document.body.classList.remove("in-workspace");workspaceViewEl.classList.add("hidden");homeViewEl.classList.remove("hidden");document.getElementById("mobileTabsEl").classList.remove("hidden");document.getElementById("wsMobileTabsEl").classList.add("hidden");showAppPage("home")}
function renderWS(){var p=active();if(!p)return;document.getElementById("projectNameTextEl").textContent=p.name||"Untitled";document.getElementById("wsFolderEl").textContent=p.folder||"General";document.getElementById("wsAvatarEl").textContent=String(p.name||"V").slice(0,1).toUpperCase();document.getElementById("webSearchLabelEl").textContent=p.web?"Web on":"Web off";document.getElementById("webSearchToggleEl").classList.toggle("on",!!p.web);var cm=AI.settings(p).confirmManual;var cml=document.getElementById("confirmModeLabelEl"),cmb=document.getElementById("confirmModeToggleEl");if(cml)cml.textContent=cm?"Confirm edits":"Auto edit";if(cmb)cmb.classList.toggle("on",!!cm);var hab=document.getElementById("edHeadAspectBtn");if(hab)hab.textContent=edAspect();renderMessages();renderStaging();renderEditor();renderChatSettingsPop();try{renderScriptsBadge()}catch(_sbe){}}
document.getElementById("projectNameEl").onclick=function(){var p=active();if(!p)return;var i=document.getElementById("projectNameInputEl");document.getElementById("projectNameEl").classList.add("hidden");i.classList.remove("hidden");i.value=p.name||"";i.focus();i.select()};
document.getElementById("projectNameInputEl").addEventListener("keydown",function(e){if(e.key==="Enter")this.blur();if(e.key==="Escape"){this.value=active().name;this.blur()}});
document.getElementById("projectNameInputEl").addEventListener("blur",function(){var p=active();if(p){p.name=this.value.trim()||p.name;p.updated=now();save()}this.classList.add("hidden");document.getElementById("projectNameEl").classList.remove("hidden");renderWS()});
document.getElementById("backBtn").onclick=goHomeAll2;
var edMobBackBtn=document.getElementById("edMobBackBtn");if(edMobBackBtn)edMobBackBtn.onclick=goHomeAll2;
var edHeadAspectBtn=document.getElementById("edHeadAspectBtn");if(edHeadAspectBtn)edHeadAspectBtn.onclick=function(){openToolSub("edit","aspect")};
var edImportUrlBtn=document.getElementById("edImportUrlBtn");if(edImportUrlBtn)edImportUrlBtn.onclick=function(){openLinkAndYouTubeModal("youtube")};
/* ================= SCRIPTS & AI NOTES LIBRARY ================= */
var SC_KINDS=[["script","Script"],["transcription","Transcription"],["captions","Captions"],["voiceover","Voiceover"],["stt","STT"],["web","Web note"],["note","Note"]];
var scTab="scripts",scKindFilter="all",scOpenId=null;
function scKindLabel(k){for(var i=0;i<SC_KINDS.length;i++)if(SC_KINDS[i][0]===k)return SC_KINDS[i][1];return k||"Note"}
function ensureScripts(p){if(!p)return[];if(!Array.isArray(p.scripts))p.scripts=[];return p.scripts}
function saveScript(p,o){
  if(!p||!o)return null;
  var arr=ensureScripts(p);
  var body=String(o.body==null?"":o.body);
  if(body.length>60000)body=body.slice(0,60000)+"\n\n…(truncated for storage — full text remains in chat)";
  var nowT=now(),s=null,i;
  for(i=0;i<arr.length;i++){if(arr[i].kind===(o.kind||"note")&&arr[i].title===String(o.title||"Untitled").slice(0,120)&&arr[i].body===body){arr[i].updated=nowT;p.updated=nowT;save();try{renderScriptsBadge()}catch(e){}return arr[i]}}
  if(o.id){for(i=0;i<arr.length;i++)if(arr[i].id===o.id){s=arr[i];break}}
  if(s){s.title=String(o.title||s.title||"Untitled").slice(0,120);s.kind=o.kind||s.kind||"note";s.body=body;s.updated=nowT;if(o.source)s.source=o.source}
  else{s={id:o.id||uid(),title:String(o.title||"Untitled").slice(0,120),kind:o.kind||"note",body:body,created:nowT,updated:nowT,source:o.source||null};arr.unshift(s)}
  p.updated=nowT;save();
  try{renderScriptsBadge()}catch(e){}
  return s;
}
function deleteScriptById(p,id){var arr=ensureScripts(p);for(var i=0;i<arr.length;i++)if(arr[i].id===id){arr.splice(i,1);p.updated=now();save();try{renderScriptsBadge()}catch(e){}return true}return false}
function getScriptById(p,id){var arr=ensureScripts(p);for(var i=0;i<arr.length;i++)if(arr[i].id===id)return arr[i];return null}
function projectArtifacts(p){var out=[];((p&&p.messages)||[]).forEach(function(m){(m.artifacts||[]).forEach(function(a){out.push({art:a,msgId:m.id})})});return out}
function segsToScriptBody(segs){return (segs||[]).map(function(s,i){var st=+s.start||0,en=(s.end!=null?+s.end:(st+(+s.dur||2.5)));return (i+1)+". ["+st.toFixed(1)+"s → "+en.toFixed(1)+"s] "+String(s.text||"")}).join("\n")}
function scBodyToOps(body,startAt){
  var ops=[],t=Math.max(0,+startAt||0);
  String(body||"").split("\n").forEach(function(raw){
    var ln=String(raw||"").trim();
    if(!ln)return;
    var mm=ln.match(/\[(\d+\.?\d*)s\s*[→>\-]+\s*(\d+\.?\d*)s\]/);
    var dur=2.5,txt=ln;
    if(mm){var a=+mm[1],b=+mm[2];if(b>a){t=Math.max(t,a);dur=Math.max(0.8,b-a)}txt=ln.replace(/^\d+\.\s*/,"").replace(/\[.*?\]\s*/,"").trim()||ln}
    else{txt=ln.replace(/^\d+\.\s*/,"")}
    if(!txt)return;
    ops.push({op:"add_text",text:txt.slice(0,300),start:Math.round(t*10)/10,dur:dur,track:"T1"});
    t+=dur+0.2;
  });
  return ops.slice(0,80);
}
function renderScriptsBadge(){var b=document.getElementById("scriptsBadgeEl");if(!b)return;var p=active();var n=p?ensureScripts(p).length:0;b.textContent=n>99?"99+":String(n);b.classList.toggle("hidden",!n)}
function openScriptsPage(tab){
  var p=active();if(!p){toast("Open a project first");return}
  if(tab)scTab=tab;
  document.getElementById("scriptsPageEl").classList.remove("hidden");
  renderScriptsPage();
}
function closeScriptsPage(){document.getElementById("scriptsPageEl").classList.add("hidden");scOpenId=null}
function renderScriptsPage(){
  var p=active();if(!p)return;
  var tabs=document.querySelectorAll("#scriptsPageEl .scTab");
  tabs.forEach(function(t){t.classList.toggle("active",t.getAttribute("data-sctab")===scTab)});
  document.getElementById("scNewBtn").style.display=scTab==="scripts"?"":"none";
  var kr=document.getElementById("scKindRow");
  kr.style.display=scTab==="scripts"?"":"none";
  kr.innerHTML="";
  var counts={};
  ensureScripts(p).forEach(function(s){counts[s.kind]=(counts[s.kind]||0)+1});
  var mkChip=function(val,label){
    var b=document.createElement("button");b.className="scKindChip"+(scKindFilter===val?" active":"");
    b.textContent=label+(val!=="all"&&counts[val]?" · "+counts[val]:"");
    b.onclick=function(){scKindFilter=val;renderScriptsPage()};kr.appendChild(b);
  };
  mkChip("all","All");
  SC_KINDS.forEach(function(k){mkChip(k[0],k[1])});
  var isEd=scEditorOpen();
  document.getElementById("scListView").classList.toggle("hidden",scTab!=="scripts"||isEd);
  document.getElementById("scArtView").classList.toggle("hidden",scTab!=="artifacts");
  document.getElementById("scEditorView").classList.toggle("hidden",!isEd);
  kr.style.display=(scTab==="scripts"&&!isEd)?"":"none";
  var cnt=document.getElementById("scCountEl");
  cnt.textContent=ensureScripts(p).length+" script(s) · "+projectArtifacts(p).length+" artifact(s) — the AI sees this library every turn";
  if(scTab==="scripts"&&!scEditorOpen())renderScriptList();
  if(scTab==="artifacts")renderScriptArtifacts();
}
function scEditorOpen(){if(scOpenId==="__new")return true;if(!scOpenId)return false;return getScriptById(active(),scOpenId)!==null}
function renderScriptList(){
  var p=active();if(!p)return;
  var lv=document.getElementById("scListView");lv.innerHTML="";
  var arr=ensureScripts(p).slice().sort(function(a,b){return(b.updated||0)-(a.updated||0)});
  if(scKindFilter!=="all")arr=arr.filter(function(s){return s.kind===scKindFilter});
  if(!arr.length){var e=document.createElement("div");e.className="scEmpty";e.textContent=scKindFilter==="all"?"No scripts yet. Everything the AI writes — scripts, transcripts, captions, voiceovers — lands here automatically. Or tap New to start one.":"No "+scKindLabel(scKindFilter).toLowerCase()+"s yet.";lv.appendChild(e);return}
  var wrap=document.createElement("div");wrap.className="scList";
  arr.forEach(function(s){
    var c=document.createElement("button");c.className="scCard";
    var top=document.createElement("div");top.className="scCardTop";
    var k=document.createElement("span");k.className="scKind k-"+s.kind;k.textContent=scKindLabel(s.kind);top.appendChild(k);
    var tm=document.createElement("span");tm.className="scTime";tm.textContent=new Date(s.updated||s.created||now()).toLocaleString();top.appendChild(tm);
    c.appendChild(top);
    var nm=document.createElement("div");nm.className="scName";nm.textContent=s.title||"Untitled";c.appendChild(nm);
    var pv=document.createElement("div");pv.className="scPrev";pv.textContent=String(s.body||"").slice(0,220)||"(empty)";c.appendChild(pv);
    c.onclick=function(){openScriptEditor(s.id)};
    wrap.appendChild(c);
  });
  lv.appendChild(wrap);
}
function renderScriptArtifacts(){
  var p=active();if(!p)return;
  var v=document.getElementById("scArtView");v.innerHTML="";
  var arts=projectArtifacts(p).slice().reverse();
  if(!arts.length){var e=document.createElement("div");e.className="scEmpty";e.textContent="No artifacts yet. Generated images, voiceovers and imported clips appear on chat cards — and are mirrored here.";v.appendChild(e);return}
  var g=document.createElement("div");g.className="scArtGrid";
  arts.forEach(function(entry){
    var art=entry.art;
    var card=document.createElement("div");card.className="scArtCard";
    if(art.kind==="image"){var im=document.createElement("img");im.src=art.localUrl||art.url||art.dataUrl||"";im.alt=art.name||"image";card.appendChild(im)}
    else if(art.kind==="video"){var vv=document.createElement("video");vv.controls=true;vv.preload="metadata";vv.src=art.localUrl||art.url||"";vv.style.cssText="width:100%;height:110px;background:#000";card.appendChild(vv)}
    else if(art.kind==="audio"){var au=document.createElement("audio");au.controls=true;au.src=art.localUrl||art.url||art.dataUrl||"";card.appendChild(au)}
    else{var ph=document.createElement("div");ph.style.cssText="height:60px;display:flex;align-items:center;justify-content:center;color:var(--mut)";ph.innerHTML=icon("file",22);card.appendChild(ph)}
    var ft=document.createElement("div");ft.className="scArtFoot";ft.textContent=art.name||art.kind||"artifact";
    var sm=document.createElement("small");sm.textContent=(art.kind||"")+(art.duration?" · "+art.duration+"s":"");ft.appendChild(sm);card.appendChild(ft);
    var ab=document.createElement("button");ab.className="scArtAdd";ab.textContent="Add to Timeline";
    ab.onclick=async function(){await ensureArtifactInProject(p,art,true);toast("Added "+(art.name||art.kind)+" to timeline")};
    card.appendChild(ab);
    g.appendChild(card);
  });
  v.appendChild(g);
}
function openScriptEditor(id){
  var p=active();if(!p)return;
  scOpenId=(id==null?"__new":id);
  var s=id==null?{title:"",kind:"script",body:"",created:now(),updated:now()}:getScriptById(p,id);
  if(!s){scOpenId=null;renderScriptsPage();return}
  document.getElementById("scTitleInp").value=s.title||"";
  document.getElementById("scKindSel").value=s.kind||"note";
  document.getElementById("scBodyInp").value=s.body||"";
  updateScriptEditorMeta();
  renderScriptsPage();
  updateScriptPreview();
}
function updateScriptEditorMeta(){
  var p=active();var m=document.getElementById("scEdMetaEl");
  var s=(scOpenId&&scOpenId!=="__new")?getScriptById(p,scOpenId):null;
  var len=String(document.getElementById("scBodyInp").value||"").length;
  m.textContent=(s?("Updated "+new Date(s.updated||s.created||now()).toLocaleString()+(s.source&&s.source.tool?" · via "+s.source.tool:"")):"New script — saved into this project")+(" · "+len+" chars");
  var kind=document.getElementById("scKindSel").value;
  document.getElementById("scSpeakBtn").classList.toggle("hidden",!(kind==="voiceover"||kind==="script"||kind==="note"));
  document.getElementById("scCapBtn").classList.toggle("hidden",!(kind==="captions"||kind==="transcription"));
  document.getElementById("scDelBtn").style.display=s?"":"none";
}
function updateScriptPreview(){var v=document.getElementById("scBodyInp").value||"";document.getElementById("scPreviewEl").innerHTML=v?md(v):'<span style="color:var(--mut)">Live markdown preview…</span>';updateScriptEditorMeta()}
document.getElementById("scriptsBtn").onclick=function(){scTab="scripts";scOpenId=null;openScriptsPage()};
document.getElementById("scBackBtn").onclick=function(){closeScriptsPage()};
document.getElementById("scNewBtn").onclick=function(){openScriptEditor(null)};
document.getElementById("scEdBackBtn").onclick=function(){scOpenId=null;renderScriptsPage()};
document.getElementById("scBodyInp").addEventListener("input",updateScriptPreview);
document.getElementById("scKindSel").onchange=function(){updateScriptEditorMeta()};
document.getElementById("scTitleInp").addEventListener("input",updateScriptEditorMeta);
document.querySelectorAll("#scriptsPageEl .scTab").forEach(function(t){t.onclick=function(){scTab=t.getAttribute("data-sctab");scOpenId=null;renderScriptsPage()}});
document.getElementById("scSaveBtn").onclick=function(){
  var p=active();if(!p)return;
  var title=document.getElementById("scTitleInp").value.trim()||"Untitled";
  var kind=document.getElementById("scKindSel").value||"note";
  var body=document.getElementById("scBodyInp").value||"";
  var s=saveScript(p,{id:scOpenId==="__new"?null:scOpenId,title:title,kind:kind,body:body,source:{tool:"manual"}});
  if(s){scOpenId=s.id;toast("Script saved");renderScriptsPage();openScriptEditor(s.id)}
};
document.getElementById("scDelBtn").onclick=async function(){
  var p=active();if(!p||!scOpenId||scOpenId==="__new")return;
  if(await askConfirm("Delete script?","This removes it from the project library.","Delete")){
    deleteScriptById(p,scOpenId);scOpenId=null;renderScriptsPage();toast("Deleted")
  }
};
document.getElementById("scCopyBtn").onclick=function(){copyText((document.getElementById("scTitleInp").value||"")+"\n\n"+(document.getElementById("scBodyInp").value||""))};
document.getElementById("scSpeakBtn").onclick=async function(){
  var txt=document.getElementById("scBodyInp").value||"";
  if(!txt.trim()){toast("Nothing to speak");return}
  try{toast("Generating voiceover…");await AI.speak(txt.slice(0,4000));}catch(e){toast("Voice error: "+(e&&e.message?e.message:String(e)).slice(0,120))}
};
document.getElementById("scCapBtn").onclick=function(){
  var p=active();if(!p)return;
  var ops=scBodyToOps(document.getElementById("scBodyInp").value,0);
  if(!ops.length){toast("No caption lines found");return}
  var E=ed();edPushHist();
  ops.forEach(function(op){
    var tc={id:uid(),kind:"text",src:"",name:"caption",start:Math.max(0,+op.start||0),dur:Math.max(0.6,+op.dur||3),text:String(op.text||"Caption"),x:50,y:82,scale:100,fontSize:28,color:"#ffffff",textBg:"rgba(2,6,23,.72)",fadeIn:0,fadeOut:0};
    try{tc.start=freeSpotOnLane(E.clips,"T1",tc.start,tc.dur,tc.id)}catch(e){}
    E.clips.push(normLayer(tc));E.sel=tc.id;
  });
  try{edActiveLane="T1"}catch(e){}
  p.updated=now();save();renderEditor();
  toast(ops.length+" caption(s) on timeline");
};
document.getElementById("clearChatBtn").onclick=async function(){var p=active();if(!p)return;if(!await askConfirm("Clear chat?","Start fresh? Media and timeline stay.","Clear chat"))return;p.messages=[];p.updated=now();save();renderMessages();toast("Chat cleared")};
document.getElementById("webSearchToggleEl").onclick=function(){var p=active();if(!p)return;p.web=!p.web;save();renderWS();toast(p.web?"Live Web Search ON":"Web Search OFF")};
document.getElementById("confirmModeToggleEl").onclick=function(){var p=active();if(!p)return;var cur=AI.settings(p);if(!p.ai)p.ai={};p.ai.confirmManual=!cur.confirmManual;save();renderWS();toast(p.ai.confirmManual?"Manual confirmation on: you'll approve each AI edit":"Auto edit on: AI applies edits directly")};
function switchPane(w){document.getElementById("mChatBtn").classList.toggle("active",w==="chat");document.getElementById("mEditorBtn").classList.toggle("active",w==="editor");var desk=window.innerWidth>=1000;document.getElementById("chatPaneEl").classList.toggle("hidden",!desk&&w!=="chat");var edPane=document.getElementById("editorPaneEl");var wasHidden=edPane.classList.contains("hidden");edPane.classList.toggle("hidden",!desk&&w!=="editor");if(!edPane.classList.contains("hidden")&&wasHidden&&activeId){try{renderTimeline();edFollowPlayhead()}catch(e){}}}
document.getElementById("mChatBtn").onclick=function(){switchPane("chat")};
document.getElementById("mEditorBtn").onclick=function(){switchPane("editor")};
window.addEventListener("resize",function(){if(activeId){var w=document.getElementById("mChatBtn").classList.contains("active")?"chat":"editor";var desk=window.innerWidth>=1000;document.getElementById("chatPaneEl").classList.toggle("hidden",!desk&&w!=="chat");document.getElementById("editorPaneEl").classList.toggle("hidden",!desk&&w!=="editor")}});
/* resizer: mouse + touch via pointer events */
var resizer=document.getElementById("resizerEl");
function applyChatW(){if(window.innerWidth>=1000){document.getElementById("chatPaneEl").style.flex="0 0 "+chatW+"px"}}
resizer.addEventListener("pointerdown",function(e){e.preventDefault();resizer.setPointerCapture(e.pointerId);var move=function(ev){var layout=document.querySelector(".wsLayout").getBoundingClientRect();var v=ev.clientX-layout.left-10;chatW=Math.max(310,Math.min(650,v));applyChatW()};var up=function(){resizer.removeEventListener("pointermove",move)};resizer.addEventListener("pointermove",move);resizer.addEventListener("pointerup",up,{once:true})});
/* chat settings popover, designed */
var chatDraft=null;
document.getElementById("chatSettingsBtn").onclick=function(){chatSettingsPopEl.classList.toggle("show")};
function renderChatSettingsPop(){
  var p=active();if(!p)return;
  var s=AI.settings(p);
  chatDraft={model:s.rawModel||"default",imageModel:s.rawImageModel||"default",ttsModel:s.rawTtsModel||"default",voice:s.rawVoice||"default",tokens:s.tokens,temp:s.temp,confirmManual:!!s.confirmManual,system:s.system};
  var el=chatSettingsPopEl;el.innerHTML="";
  var h=document.createElement("div");h.style.cssText="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px";
  h.innerHTML='<strong style="font-size:13px;display:flex;align-items:center;gap:8px">'+icon("sliders",16)+"Chat AI &amp; Model Defaults</strong>";
  var x=document.createElement("button");x.className="iconBtn";x.style.width="30px";x.style.height="30px";x.innerHTML=icon("x",15);x.onclick=function(){el.classList.remove("show")};h.appendChild(x);el.appendChild(h);
  var keyWrap=document.createElement("div");keyWrap.className="field";keyWrap.style.margin="0 0 8px";
  var keyLbl=document.createElement("label");keyLbl.style.cssText="font-size:11px;font-weight:800;color:var(--mut);display:block;margin-bottom:5px";keyLbl.textContent="GEMINI API KEY \u2014 CHANGE ANYTIME";keyWrap.appendChild(keyLbl);
  var keyRow=document.createElement("div");keyRow.className="keyRow";
  var keyInp=document.createElement("input");keyInp.type="password";keyInp.className="inp";keyInp.placeholder="AIza... \u2014 paste key, auto-saved";keyInp.value=geminiApiKey()||"";keyInp.autocomplete="off";keyInp.spellcheck=false;keyRow.appendChild(keyInp);
  var keyTgl=document.createElement("button");keyTgl.type="button";keyTgl.className="btn btn-ghost btn-sm";keyTgl.textContent="Show";keyTgl.onclick=function(){keyInp.type=(keyInp.type==="password")?"text":"password";keyTgl.textContent=(keyInp.type==="password")?"Show":"Hide"};keyRow.appendChild(keyTgl);
  keyWrap.appendChild(keyRow);el.appendChild(keyWrap);
  var debK=null;keyInp.addEventListener("input",function(){clearTimeout(debK);debK=setTimeout(function(){setGeminiApiKey(keyInp.value);chatDraft.apiKey=keyInp.value;checkGeminiStatus(apiNote,chatDraft.model)},450)});
  chatDraft.apiKey=keyInp.value;
  var apiNote=document.createElement("div");apiNote.className="apiBadge checking";apiNote.id="chatApiStatusEl";
  apiNote.innerHTML='<span class="dot"></span><span><b>Checking Gemini connection\u2026</b></span>';
  el.appendChild(apiNote);
  checkGeminiStatus(apiNote,chatDraft.model);
  var ml=document.createElement("div");ml.style.cssText="font-size:11px;font-weight:800;color:var(--mut);margin-bottom:6px";ml.textContent="TEXT & MULTIMODAL MODEL";el.appendChild(ml);
  var mg=document.createElement("div");mg.className="modelGrid";modelGrid(mg,chatDraft.model,function(v){chatDraft.model=v});el.appendChild(mg);
  var m2=document.createElement("div");m2.style.cssText="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;margin-top:10px";
  var imWrap=document.createElement("div"),ttWrap=document.createElement("div"),voWrap=document.createElement("div");
  buildCustomDropdown(imWrap,IMAGE_MODELS,chatDraft.imageModel,function(v){chatDraft.imageModel=v});
  buildCustomDropdown(ttWrap,TTS_MODELS,chatDraft.ttsModel,function(v){chatDraft.ttsModel=v});
  buildCustomDropdown(voWrap,VOICES,chatDraft.voice,function(v){chatDraft.voice=v});
  m2.appendChild(field("Image model",imWrap));m2.appendChild(field("TTS model",ttWrap));m2.appendChild(field("Voice",voWrap));el.appendChild(m2);
  var row=document.createElement("div");row.style.cssText="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:4px";
  var t1=document.createElement("div");t1.innerHTML='<label style="font-size:11px;color:var(--mut);font-weight:700">Max tokens: <b class="tv">'+chatDraft.tokens+"</b></label>";
  var r1=document.createElement("input");r1.type="range";r1.min="128";r1.max="8192";r1.step="128";r1.value=chatDraft.tokens;r1.oninput=function(){chatDraft.tokens=+r1.value;t1.querySelector(".tv").textContent=r1.value};t1.appendChild(r1);row.appendChild(t1);
  var t2=document.createElement("div");t2.innerHTML='<label style="font-size:11px;color:var(--mut);font-weight:700">Temperature: <b class="pv">'+chatDraft.temp+"</b></label>";
  var r2=document.createElement("input");r2.type="range";r2.min="0";r2.max="1.5";r2.step="0.1";r2.value=chatDraft.temp;r2.oninput=function(){chatDraft.temp=+r2.value;t2.querySelector(".pv").textContent=r2.value};t2.appendChild(r2);row.appendChild(t2);el.appendChild(row);
  var cmWrap=document.createElement("label");cmWrap.style.cssText="display:flex;align-items:center;gap:8px;margin-top:10px;font-size:12px;font-weight:700;color:#e2e8f0;cursor:pointer";
  var cmChk=document.createElement("input");cmChk.type="checkbox";cmChk.checked=!!chatDraft.confirmManual;cmChk.style.cssText="width:15px;height:15px;accent-color:#6366f1";cmChk.onchange=function(){chatDraft.confirmManual=cmChk.checked};
  cmWrap.appendChild(cmChk);cmWrap.appendChild(document.createTextNode("Confirm every AI timeline change manually"));el.appendChild(cmWrap);
  var sl=document.createElement("div");sl.className="field";sl.style.marginTop="10px";
  var ta=document.createElement("textarea");ta.className="inp sysInput";ta.rows=2;ta.value=chatDraft.system||"";ta.placeholder="You are a video-editing copilot...";sl.appendChild(field("System instruction",ta));el.appendChild(sl);
  var btnRow=document.createElement("div");btnRow.style.cssText="display:flex;gap:8px;align-items:center;margin-top:6px;flex-wrap:wrap";
  var sv=document.createElement("button");sv.className="btn btn-primary btn-sm";sv.innerHTML=icon("check",14)+"Save chat settings";
  sv.onclick=function(){
    var p2=active();if(!p2)return;
    try{if(typeof keyInp!=="undefined"&&keyInp)setGeminiApiKey(keyInp.value)}catch(e){}
    p2.ai={model:chatDraft.model,imageModel:chatDraft.imageModel,ttsModel:chatDraft.ttsModel,voice:chatDraft.voice,tokens:chatDraft.tokens,temp:chatDraft.temp,confirmManual:!!chatDraft.confirmManual,system:ta.value};
    p2.updated=now();save();el.classList.remove("show");renderWS();toast("Chat settings saved");
  };
  var rst=document.createElement("button");rst.className="btn btn-ghost btn-sm";rst.innerHTML=icon("regen",14)+"Reset to Defaults";
  rst.onclick=function(){
    var p2=active();if(!p2)return;
    var d0=defaultGlobal();
    p2.ai={model:"default",imageModel:"default",ttsModel:"default",voice:"default",tokens:d0.tokens,temp:d0.temp,confirmManual:false,system:d0.system};
    p2.updated=now();save();renderChatSettingsPop();renderWS();toast("Reset to Generative API defaults");
  };
  btnRow.appendChild(sv);btnRow.appendChild(rst);el.appendChild(btnRow);
}
/* uploads, docs reading, YouTube (>30m) & Website Scraper */
var pendingKind="image";
function askFiles(k,a){pendingKind=k;fileInputEl.accept=a;fileInputEl.value="";fileInputEl.click()}
document.getElementById("attachImageBtn").onclick=function(){askFiles("image","image/*")};
document.getElementById("attachVideoBtn").onclick=function(){askFiles("video","video/*")};
document.getElementById("attachAudioBtn").onclick=function(){askFiles("audio","audio/*")};
document.getElementById("attachDocBtn").onclick=function(){askFiles("document",".pdf,.txt,.md,.doc,.docx,.csv,.json,.html,.xml,.srt,.vtt,.ppt,.pptx,.xls,.xlsx,.js,.ts,.py,.css,*")};
document.getElementById("linkBtn").onclick=function(){openLinkAndYouTubeModal("youtube")};

function parseSecInput(v){
  var s=String(v||"").trim();if(!s)return undefined;
  if(/^\d+(\.\d+)?$/.test(s))return parseFloat(s);
  var parts=s.split(":").map(Number);
  if(parts.some(isNaN))return undefined;
  if(parts.length===2)return parts[0]*60+parts[1];
  if(parts.length===3)return parts[0]*3600+parts[1]*60+parts[2];
  return undefined;
}
function docExtInfo(name,mime){
  var m=String(name||"").match(/\.([a-z0-9]{1,6})$/i);
  var ext=m?m[1].toLowerCase():"";
  if(ext==="pdf"||mime==="application/pdf")return{cls:"t-pdf",badge:"PDF",label:"PDF Document"};
  if(ext==="docx"||ext==="doc")return{cls:"t-docx",badge:"DOCX",label:"Word Document"};
  if(ext==="xlsx"||ext==="xls"||ext==="csv")return{cls:"t-xlsx",badge:ext.toUpperCase(),label:"Spreadsheet"};
  if(ext==="pptx"||ext==="ppt")return{cls:"t-pptx",badge:"PPTX",label:"Presentation"};
  if(ext==="srt"||ext==="vtt")return{cls:"t-sub",badge:ext.toUpperCase(),label:"Subtitles"};
  if(/^(js|ts|tsx|jsx|py|html|css|json|xml|sql|sh|yaml|yml)$/.test(ext))return{cls:"t-code",badge:ext.toUpperCase(),label:"Code / Data"};
  return{cls:"t-doc",badge:(ext||"DOC").toUpperCase(),label:"Text Document"};
}
function fileToBase64Raw(file){
  return new Promise(function(resolve,reject){
    var r=new FileReader();
    r.onload=function(){var s=String(r.result||"");var c=s.indexOf(",");resolve(c>=0?s.slice(c+1):"")};
    r.onerror=function(){reject(new Error("Read failed"))};
    r.readAsDataURL(file);
  });
}
function openLinkAndYouTubeModal(defaultTab){
  var activeTab=defaultTab==="web"?"web":"youtube";
  var w=document.createElement("div");
  var tabBar=document.createElement("div");tabBar.className="ytTabBar";
  var tabYt=document.createElement("button");tabYt.type="button";tabYt.className="ytTabBtn";tabYt.innerHTML=icon("play",13)+"<span>YouTube Video (&gt;30m)</span>";
  var tabWeb=document.createElement("button");tabWeb.type="button";tabWeb.className="ytTabBtn";tabWeb.innerHTML=icon("globe",13)+"<span>Website Scraper &amp; Media</span>";
  tabBar.appendChild(tabYt);tabBar.appendChild(tabWeb);w.appendChild(tabBar);

  var ytPane=document.createElement("div");
  var webPane=document.createElement("div");
  w.appendChild(ytPane);w.appendChild(webPane);

  var syncTabs=function(){
    tabYt.classList.toggle("active",activeTab==="youtube");
    tabWeb.classList.toggle("active",activeTab==="web");
    ytPane.classList.toggle("hidden",activeTab!=="youtube");
    webPane.classList.toggle("hidden",activeTab!=="web");
  };
  tabYt.onclick=function(){activeTab="youtube";syncTabs()};
  tabWeb.onclick=function(){activeTab="web";syncTabs()};

  // --- Tab 1: YouTube Importer (>30 min supported) ---
  var ytRow=document.createElement("div");ytRow.style.cssText="display:flex;gap:8px;align-items:center";
  var ytInp=textInput("","https://www.youtube.com/watch?v=... or youtu.be/...");ytInp.style.flex="1";
  var ytInspectBtn=document.createElement("button");ytInspectBtn.type="button";ytInspectBtn.className="btn btn-ghost btn-sm";ytInspectBtn.innerHTML=icon("search",14)+"<span>Inspect</span>";
  ytRow.appendChild(ytInp);ytRow.appendChild(ytInspectBtn);
  ytPane.appendChild(field("YouTube URL (supports long-form 30m–3hr+ videos)",ytRow));

  var ytInfoWrap=document.createElement("div");ytPane.appendChild(ytInfoWrap);
  var ytInspected=null;

  var ytCfg=document.createElement("div");ytCfg.style.cssText="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;margin-top:8px";
  var ytQual=document.createElement("select");ytQual.className="inp";
  [["480p","480p Balanced (Fast)"],["720p","720p HD"],["360p","360p Compact"],["audio","Audio Only (.m4a)"]].forEach(function(o){var op=document.createElement("option");op.value=o[0];op.textContent=o[1];ytQual.appendChild(op)});
  var ytCrop=document.createElement("select");ytCrop.className="inp";
  [["none","Original Aspect"],["16:9","Crop 16:9 Wide"],["9:16","Crop 9:16 Vertical"],["1:1","Crop 1:1 Square"],["4:5","Crop 4:5 Portrait"]].forEach(function(o){var op=document.createElement("option");op.value=o[0];op.textContent=o[1];ytCrop.appendChild(op)});
  var ytStart=textInput("","0:00 (optional)");
  var ytEnd=textInput("","Full or mm:ss");
  ytCfg.appendChild(field("Quality",ytQual));
  ytCfg.appendChild(field("Crop Aspect",ytCrop));
  ytCfg.appendChild(field("Trim Start",ytStart));
  ytCfg.appendChild(field("Trim End",ytEnd));
  ytPane.appendChild(ytCfg);

  var ytCapLbl=document.createElement("label");ytCapLbl.style.cssText="display:flex;align-items:center;gap:8px;font-size:12px;color:var(--mut);margin:8px 0 10px;cursor:pointer";
  var ytCapChk=document.createElement("input");ytCapChk.type="checkbox";ytCapChk.checked=true;ytCapChk.style.accentColor="#6366f1";
  ytCapLbl.appendChild(ytCapChk);ytCapLbl.appendChild(document.createTextNode("Also import YouTube captions onto Text track (if available)"));
  ytPane.appendChild(ytCapLbl);

  var ytStatus=document.createElement("div");ytStatus.style.cssText="font-size:11.5px;color:var(--mut);margin-bottom:8px";ytPane.appendChild(ytStatus);

  var ytActs=document.createElement("div");ytActs.style.cssText="display:flex;gap:8px;flex-wrap:wrap";
  var ytDlBtn=document.createElement("button");ytDlBtn.type="button";ytDlBtn.className="btn btn-primary btn-sm";ytDlBtn.innerHTML=icon("download",14)+"<span>Download &amp; Add to Workspace</span>";
  var ytAttachBtn=document.createElement("button");ytAttachBtn.type="button";ytAttachBtn.className="btn btn-ghost btn-sm";ytAttachBtn.innerHTML=icon("chat",14)+"<span>Attach to Chat for AI</span>";
  ytActs.appendChild(ytDlBtn);ytActs.appendChild(ytAttachBtn);ytPane.appendChild(ytActs);
  var ytModeNote=document.createElement("div");ytModeNote.className="ytRealNote";ytModeNote.textContent="Real-file mode (yt-dlp style): resolves a direct MP4 with audio and saves real bytes into your project. Fully trimmable, effects/speed/split all work. If YouTube blocks a video you get a clear error, never a watch-only reference.";ytPane.appendChild(ytModeNote);

  ytInspectBtn.onclick=async function(){
    var u=(ytInp.value||"").trim();if(!u){toast("Paste a YouTube URL first");return}
    ytInspectBtn.disabled=true;ytStatus.textContent="Inspecting YouTube metadata & transcript…";
    try{
      var info=await AI.postJson("/api/tools/youtube/inspect",{url:u});
      ytInspected=info;
      var mins=Math.floor((info.durationSec||0)/60),secs=Math.floor((info.durationSec||0)%60);
      ytInfoWrap.innerHTML='<div class="ytPreviewBox"><img src="'+esc(info.thumbnail||"")+'" alt="" /><div style="min-width:0;flex:1"><div style="font-weight:800;font-size:13px;color:var(--txt);margin-bottom:3px">'+esc(info.title||"YouTube Video")+'</div><div style="font-size:11.5px;color:var(--mut)">'+esc(info.channel||"")+' · <b>'+mins+"m "+secs+"s</b>"+(info.isLongForm?' · <span style="color:#0284c7">Long-form (&gt;30m)</span>':"")+'</div><div style="font-size:11px;color:var(--mut);margin-top:4px">'+(info.transcript&&info.transcript.length?(info.transcript.length+" timed caption lines ready for scripts & subtitles"):"No native captions found — Gemini can still transcribe audio.")+"</div></div></div>";
      ytStatus.textContent="Ready to download full video, trim a section, or send to AI chat.";
    }catch(err){
      ytStatus.textContent="Error: "+(err&&err.message?err.message:"Inspect failed");
    }
    ytInspectBtn.disabled=false;
  };

  ytDlBtn.onclick=async function(){
    var u=(ytInp.value||"").trim();if(!u){toast("Paste a YouTube URL first");return}
    var p=active();if(!p){toast("Open a project first");return}
    ytDlBtn.disabled=true;ytInspectBtn.disabled=true;
    ytStatus.textContent="Resolving a real downloadable file (yt-dlp style, with audio)…";
    try{
      var dl=await AI.postJson("/api/tools/youtube/download",{
        url:u,
        quality:ytQual.value||"480p",
        cropAspect:ytCrop.value||"none",
        startSec:parseSecInput(ytStart.value),
        endSec:parseSecInput(ytEnd.value)
      });
      var mid=uid();
      var durVal=dl.clippedDurationSec||dl.fullDurationSec||60;
      var mediaOffset=dl.startSec||0;
      ytStatus.textContent="Downloading real file bytes into your project…";
      var saveStreamBlob=async function(fileUrl){
        var rr=await CANVAS_RT.streamFetch(fileUrl);
        if(!rr.ok)throw new Error("File download failed (HTTP "+rr.status+")");
        var ab=await rr.arrayBuffer();
        return new Blob([ab],{type:(rr.headers.get("content-type")||"video/mp4").split(";")[0]});
      };
      var vBlob=await saveStreamBlob(dl.url);
      await MediaDB.put(mid,vBlob);
      var vUrl="";try{vUrl=URL.createObjectURL(vBlob);MEDIA_URLS[mid]=vUrl}catch(e){}
      var mItem={
        id:mid,artifactId:dl.id,kind:dl.kind==="audio"?"audio":"video",name:dl.name||dl.title||"YouTube Video",
        size:vBlob.size||0,mime:dl.mimeType||(dl.kind==="audio"?"audio/mp4":"video/mp4"),
        url:"",dur:durVal,thumbUrl:dl.thumbnail||"",youtubeId:dl.videoId||ytId(u)||""
      };
      p.media.unshift(mItem);
      var E=ed();edPushHist();
      var startAt=edPlay.t||0;
      if(dl.kind==="audio"){
        var ac={id:uid(),kind:"audio",mediaId:mid,src:"",name:mItem.name,start:startAt,dur:durVal,mediaOffset:mediaOffset,x:50,y:90,scale:100};
        E.clips.push(normLayer(ac));E.sel=ac.id;edActiveLane="A1";
      }else{
        addLayerFromMedia(mid,{x:50,y:50,start:startAt,dur:durVal,mediaOffset:mediaOffset,track:"V1"});
        if(dl.pairUrl){
          ytStatus.textContent="HD video is video-only — fetching its matching audio…";
          var aMid=uid();
          var aBlob=await saveStreamBlob(dl.pairUrl);
          await MediaDB.put(aMid,aBlob);
          try{MEDIA_URLS[aMid]=URL.createObjectURL(aBlob)}catch(e2){}
          p.media.unshift({id:aMid,kind:"audio",name:mItem.name+" (audio)",size:aBlob.size||0,mime:dl.pairMimeType||"audio/mp4",url:"",dur:durVal,thumbUrl:"",youtubeId:mItem.youtubeId});
          E.clips.push(normLayer({id:uid(),kind:"audio",mediaId:aMid,src:"",name:mItem.name+" (audio)",start:startAt,dur:durVal,mediaOffset:mediaOffset,x:50,y:90,scale:100}));
        }
      }
      if(ytCapChk.checked&&Array.isArray(dl.transcript)&&dl.transcript.length){
        dl.transcript.slice(0,250).forEach(function(seg){
          E.clips.push(normLayer({id:uid(),kind:"text",src:"",name:"caption",start:Math.round((startAt+(+seg.start||0))*100)/100,dur:Math.max(0.8,+seg.dur||2.4),text:String(seg.text||""),x:50,y:84,scale:100,fontSize:26,color:"#ffffff",textBg:"rgba(2,6,23,.74)"}));
        });
      }
      p.updated=now();save();renderEditor();closeModal();
      toast("Imported REAL YouTube "+(dl.kind==="audio"?"audio":"video")+" file ("+fmtMS(durVal)+") — fully editable!");
    }catch(err){
      ytStatus.textContent="Download error: "+(err&&err.message?err.message:"Failed");
      toast(err&&err.message?err.message:"Download failed");
      ytDlBtn.disabled=false;ytInspectBtn.disabled=false;
    }
  };

  ytAttachBtn.onclick=function(){
    var u=(ytInp.value||"").trim();if(!u){toast("Paste a YouTube URL first");return}
    var yid=ytId(u);
    staging.push({
      id:uid(),kind:yid?"youtube":"link",
      name:(ytInspected&&ytInspected.title)?ytInspected.title:u,
      title:(ytInspected&&ytInspected.title)||"",
      channel:(ytInspected&&ytInspected.channel)||"",
      dur:(ytInspected&&ytInspected.durationSec)||0,
      thumbUrl:(ytInspected&&ytInspected.thumbnail)||(yid?"https://i.ytimg.com/vi/"+yid+"/hqdefault.jpg":""),
      youtubeId:yid||"",
      transcriptText:(ytInspected&&ytInspected.fullTranscriptText)||"",
      url:u,size:0
    });
    renderStaging();closeModal();toast("YouTube link attached to chat");
  };

  // --- Tab 2: Website Scraper & Media Extractor ---
  var webRow=document.createElement("div");webRow.style.cssText="display:flex;gap:8px;align-items:center";
  var webInp=textInput("","https://example.com/article-or-page");webInp.style.flex="1";
  var webScrapeBtn=document.createElement("button");webScrapeBtn.type="button";webScrapeBtn.className="btn btn-primary btn-sm";webScrapeBtn.innerHTML=icon("globe",14)+"<span>Scrape</span>";
  webRow.appendChild(webInp);webRow.appendChild(webScrapeBtn);
  webPane.appendChild(field("Website URL to read content & extract media",webRow));

  var webOut=document.createElement("div");webPane.appendChild(webOut);
  var scrapedObj=null;

  var webActs=document.createElement("div");webActs.style.cssText="display:flex;gap:8px;margin-top:10px;flex-wrap:wrap";
  var webAttachBtn=document.createElement("button");webAttachBtn.type="button";webAttachBtn.className="btn btn-ghost btn-sm";webAttachBtn.innerHTML=icon("chat",14)+"<span>Attach Scraped Page to Chat</span>";
  webActs.appendChild(webAttachBtn);webPane.appendChild(webActs);

  webScrapeBtn.onclick=async function(){
    var u=(webInp.value||"").trim();if(!u){toast("Enter a website URL first");return}
    webScrapeBtn.disabled=true;
    webOut.innerHTML='<div style="font-size:12px;color:var(--mut);padding:8px 0">Scraping page text &amp; discovering downloadable media…</div>';
    try{
      var sc=await AI.postJson("/api/tools/scrape-url",{url:u});
      scrapedObj=sc;
      webOut.innerHTML="";
      var card=document.createElement("div");card.style.cssText="border:1px solid var(--line);border-radius:12px;padding:10px;background:rgba(2,6,23,.5)";
      card.innerHTML='<div style="font-weight:800;font-size:13px;color:#fff">'+esc(sc.title||sc.hostname)+'</div><div style="font-size:11px;color:#94a3b8;margin:3px 0 6px">'+esc(sc.finalUrl)+'</div><div style="font-size:11.5px;color:#cbd5e1;max-height:84px;overflow-y:auto;line-height:1.45">'+esc((sc.textContent||sc.description||"").slice(0,900))+"</div>";
      webOut.appendChild(card);
      if(Array.isArray(sc.media)&&sc.media.length){
        var mh=document.createElement("div");mh.style.cssText="font-size:11px;font-weight:800;color:var(--mut);margin-top:10px";mh.textContent="DISCOVERED MEDIA ("+sc.media.length+") — CLICK TO DOWNLOAD INTO PROJECT";
        webOut.appendChild(mh);
        var grid=document.createElement("div");grid.className="scrapeMediaGrid";
        sc.media.slice(0,18).forEach(function(item){
          var box=document.createElement("div");box.className="scrapeMediaItem";
          if(item.kind==="image"){
            var im=document.createElement("img");im.src=item.url;im.loading="lazy";box.appendChild(im);
          }else{
            var ph=document.createElement("div");ph.className="smPh";ph.innerHTML=icon(item.kind==="video"?"film":"mic",20);box.appendChild(ph);
          }
          var ft=document.createElement("div");ft.className="smFoot";
          var cap=document.createElement("div");cap.style.cssText="font-size:10px;color:#cbd5e1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis";cap.textContent=(item.kind||"media").toUpperCase()+" · "+(item.alt||item.url.split("/").pop()||"asset");
          var dlB=document.createElement("button");dlB.type="button";dlB.className="miniIconBtn";dlB.innerHTML=icon("download",11)+"<span>Import</span>";
          dlB.onclick=async function(){
            var p=active();if(!p){toast("Open a project first");return}
            dlB.disabled=true;dlB.textContent="Downloading…";
            try{
              var dl=await AI.postJson("/api/tools/download-media",{url:item.url,kindHint:item.kind});
              var mid=uid();
              p.media.unshift({id:mid,artifactId:dl.id,kind:dl.kind,name:dl.name,size:dl.size||0,mime:dl.mimeType,url:dl.url,dur:dl.duration||4,thumbUrl:dl.kind==="image"?dl.url:""});
              addLayerFromMedia(mid,{x:50,y:50,start:edPlay.t||0,dur:dl.duration||4,track:dl.kind==="audio"?"A1":"V1"});
              p.updated=now();save();renderEditor();
              dlB.textContent="Imported ✓";toast("Imported "+dl.name+" to timeline");
            }catch(e2){
              dlB.disabled=false;dlB.textContent="Retry";toast(e2&&e2.message?e2.message:"Import failed");
            }
          };
          ft.appendChild(cap);ft.appendChild(dlB);box.appendChild(ft);grid.appendChild(box);
        });
        webOut.appendChild(grid);
      }
    }catch(err){
      webOut.innerHTML='<div style="color:#fca5a5;font-size:12px;padding:6px 0">'+esc(err&&err.message?err.message:"Scrape failed")+"</div>";
    }
    webScrapeBtn.disabled=false;
  };

  webAttachBtn.onclick=function(){
    var u=(webInp.value||"").trim();if(!u){toast("Enter a website URL first");return}
    if(!/^https?:\/\//i.test(u))u="https://"+u;
    staging.push({
      id:uid(),kind:"link",
      name:(scrapedObj&&scrapedObj.title)?scrapedObj.title:u,
      url:(scrapedObj&&scrapedObj.finalUrl)||u,
      scraped:scrapedObj||null,
      size:0
    });
    renderStaging();closeModal();toast("Website attached to chat");
  };

  syncTabs();
  openModal({title:"YouTube & Website Media Importer",wide:true,body:w,actions:[{label:"Close"}]});
}

fileInputEl.addEventListener("change",function(){
  var fs=fileInputEl.files;if(!fs||!fs.length)return;
  var added=0,tooBig=0;
  Array.prototype.forEach.call(fs,function(f){
    if(f.size>MAX_MEDIA_BYTES){tooBig++;return}
    added++;
    var kind=detectMediaKind(f,pendingKind);
    var t=f.type||guessMime(f.name,kind);
    var it={id:uid(),kind:kind,name:f.name||"file",size:f.size||0,mime:t,thumbUrl:""};
    if(kind==="image"||kind==="video"||kind==="audio"){
      var u="";try{u=URL.createObjectURL(f);MEDIA_URLS[it.id]=u}catch(e){}
      MediaDB.put(it.id,f);
      if(u){
        probeMediaMeta(u,kind).then(function(meta){
          if(meta.thumbUrl)it.thumbUrl=meta.thumbUrl;
          if(meta.dur)it.dur=meta.dur;
          renderStaging();
        });
      }
    }else if(kind==="document"){
      var dInfo=docExtInfo(f.name,t);
      it.docFormat=dInfo.badge;
      var isPdf=(dInfo.badge==="PDF");
      var isOffice=/^(DOCX|PPTX|XLSX)$/.test(dInfo.badge);
      if(isPdf){
        MediaDB.put(it.id,f);
        it.textPreview="";
      }else if(isOffice&&f.size<=24*1024*1024){
        fileToBase64Raw(f).then(function(b64){
          return AI.postJson("/api/tools/extract-doc",{fileName:f.name,mimeType:t,base64:b64});
        }).then(function(res){
          if(res&&res.text){it.textPreview=String(res.text).slice(0,32000);renderStaging()}
        }).catch(function(){});
      }else if(t.indexOf("text/")===0||/\.(json|csv|md|txt|html|xml|srt|vtt|js|ts|tsx|jsx|py|css|sql|yaml|yml|log)$/i.test(f.name||"")||f.size<512000){
        var r2=new FileReader();
        r2.onload=function(){try{it.textPreview=String(r2.result||"").slice(0,32000);renderStaging()}catch(e){}};
        r2.readAsText(f.slice(0,65536));
      }
    }
    staging.push(it);
  });
  renderStaging();
  if(tooBig)toast("Skipped "+tooBig+" file(s) over 1 GB limit");
  if(added)toast("Staged "+added+" file(s) — pinned above input");
});

function renderMediaCardEl(m,opts){
  opts=opts||{};
  var card=document.createElement("div");
  var uStr=m.url||m.name||"";
  var yid=m.youtubeId||(m.kind==="link"||m.kind==="youtube"?ytId(uStr):null);
  var kind=yid?"youtube":(m.kind||"document");
  var thUrl=mediaThumb(m)||(yid?"https://i.ytimg.com/vi/"+yid+"/hqdefault.jpg":"");

  if(kind==="image"){
    card.className="attCard t-image";
    card.innerHTML='<div class="attThumb">'+(thUrl?'<img src="'+esc(thUrl)+'" alt="" draggable="false" />':icon("image",24))+'<span class="attTypeBadge">IMG</span></div><div class="attFoot"><div class="attName">'+esc(m.name||"Image")+'</div><div class="attSub">'+(m.size?fmtBytes(m.size):"Image")+"</div></div>";
  }else if(kind==="video"){
    card.className="attCard t-video";
    card.innerHTML='<div class="attThumb">'+(thUrl?'<img src="'+esc(thUrl)+'" alt="" draggable="false" />':icon("film",24))+'<div class="attPlayBadge"><span>'+icon("play",13)+'</span></div><span class="attTypeBadge">VIDEO</span>'+(m.dur?'<span class="attDurPill">'+esc(fmtMS(m.dur))+"</span>":"")+'</div><div class="attFoot"><div class="attName">'+esc(m.name||"Video")+'</div><div class="attSub">'+(m.dur?fmtMS(m.dur)+(m.size?" · ":""):"")+(m.size?fmtBytes(m.size):"")+"</div></div>";
  }else if(kind==="youtube"){
    card.className="attCard t-youtube";
    card.innerHTML='<div class="attThumb">'+(thUrl?'<img src="'+esc(thUrl)+'" alt="" draggable="false" />':icon("play",24))+'<div class="attPlayBadge"><span>'+icon("play",13)+'</span></div><span class="attTypeBadge">YouTube</span>'+(m.dur?'<span class="attDurPill">'+esc(fmtMS(m.dur))+"</span>":"")+'</div><div class="attFoot"><div class="attName">'+esc(m.title||m.name||"YouTube Video")+'</div><div class="attSub">'+esc(m.channel||"youtube.com")+(m.transcriptText?" · Transcript ready":"")+"</div></div>";
  }else if(kind==="audio"){
    card.className="attCard t-audio";
    card.innerHTML='<div class="attIcoBox">'+icon("mic",16)+'<span>AUDIO</span></div><div class="attMeta"><div class="attName">'+esc(m.name||"Audio")+'</div><div class="attSub">'+(m.dur?fmtMS(m.dur)+" · ":"")+(m.size?fmtBytes(m.size):"Audio clip")+"</div></div>";
  }else if(kind==="link"){
    var host="";try{host=new URL(uStr).hostname}catch(e){host=uStr.slice(0,28)}
    var mc=(m.scraped&&Array.isArray(m.scraped.media))?m.scraped.media.length:0;
    card.className="attCard t-link";
    card.innerHTML='<div class="attIcoBox">'+icon("globe",16)+'<span>WEB</span></div><div class="attMeta"><div class="attName">'+esc((m.scraped&&m.scraped.title)||m.name||host)+'</div><div class="attSub">'+esc(host)+(mc?" · "+mc+" media":"")+"</div></div>";
  }else{
    var di=docExtInfo(m.name,m.mime);
    var exTxt=m.textPreview?String(m.textPreview).replace(/\s+/g," ").trim().slice(0,90):"";
    card.className="attCard "+di.cls;
    card.innerHTML='<div class="attIcoBox">'+icon("file",15)+"<span>"+esc(di.badge)+'</span></div><div class="attMeta"><div class="attName">'+esc(m.name||"Document")+'</div><div class="attSub">'+esc(di.label)+(m.size?" · "+fmtBytes(m.size):"")+(di.badge==="PDF"?" · AI readable":"")+"</div>"+(exTxt?'<div class="attExcerpt">'+esc(exTxt)+"</div>":"")+"</div>";
  }
  card.onclick=function(){previewMedia(m)};
  return card;
}

function renderStaging(){
  stagingEl.innerHTML="";stagingEl.classList.toggle("show",staging.length>0);
  staging.forEach(function(m){
    var c=document.createElement("div");c.className="stageChip";
    var uStr=m.url||m.name||"";
    var yid=m.youtubeId||(m.kind==="link"||m.kind==="youtube"?ytId(uStr):null);
    var thUrl=mediaThumb(m)||(yid?"https://i.ytimg.com/vi/"+yid+"/hqdefault.jpg":"");
    if(thUrl){var im=document.createElement("img");im.src=thUrl;im.draggable=false;c.appendChild(im)}
    else{
      var ph=document.createElement("div");ph.className="stagePh";
      if(m.kind==="document"){var di=docExtInfo(m.name,m.mime);ph.innerHTML=icon("file",22)+'<span style="font-size:9px;font-weight:900;margin-left:3px">'+esc(di.badge)+"</span>"}
      else{ph.innerHTML=icon(m.kind==="audio"?"mic":(yid?"play":m.kind==="link"?"globe":m.kind==="video"?"film":"file"),24)}
      c.appendChild(ph);
    }
    var s=document.createElement("div");s.className="st";
    var tag=yid?"YT":(m.kind==="document"?docExtInfo(m.name,m.mime).badge:(m.kind||"file").toUpperCase());
    s.textContent=tag+" · "+(m.name||"").slice(0,22);c.appendChild(s);
    c.onclick=function(){previewMedia(m)};
    var rm=document.createElement("button");rm.className="rm";rm.innerHTML=icon("x",13)+"<span>Remove</span>";
    rm.onclick=function(e){e.stopPropagation();staging=staging.filter(function(x){return x.id!==m.id});renderStaging()};
    c.appendChild(rm);stagingEl.appendChild(c);
  });
}
function ytId(u){var m=String(u||"").match(/(?:youtube\.com\/(?:watch\?(?:[^#\s]*&)?v=|shorts\/|embed\/|live\/)|youtu\.be\/)([\w-]{11})/);return m?m[1]:null}
async function previewMedia(m){
  var root=document.getElementById("previewModalRootEl");root.innerHTML="";
  var src=mediaSrc(m);
  if(!src&&m&&m.id){src=await MediaDB.urlFor(m.id)}
  var back=document.createElement("div");back.className="modalBack";var mo=document.createElement("div");mo.className="modal wide";
  var h=document.createElement("div");h.className="modalHead";var t=document.createElement("h3");t.textContent=(m.kind||"file")+": "+(m.title||m.name||"")+(m.size?" ("+fmtBytes(m.size)+")":"");h.appendChild(t);
  var x=document.createElement("button");x.className="iconBtn";x.innerHTML=icon("x",16);x.onclick=closeModal;h.appendChild(x);mo.appendChild(h);
  var body=document.createElement("div");
  var yid=m.youtubeId||ytId(m.url||m.name);
  if((m.kind==="link"||m.kind==="youtube")&&yid){
    var f=document.createElement("iframe");f.width="100%";f.height="380";f.src="https://www.youtube.com/embed/"+yid;f.allowFullscreen=true;f.style.border="0";f.style.borderRadius="12px";body.appendChild(f);
    if(m.transcriptText){var preY=document.createElement("pre");preY.style.cssText="white-space:pre-wrap;font-size:11.5px;color:var(--mut);max-height:160px;overflow-y:auto;margin-top:10px;padding:8px;background:rgba(2,6,23,.5);border-radius:10px";preY.textContent=m.transcriptText.slice(0,6000);body.appendChild(preY)}
  }else if(m.kind==="link"){
    var a=document.createElement("a");a.href=m.url||m.name;a.target="_blank";a.rel="noopener noreferrer";a.className="btn btn-primary btn-sm";a.innerHTML=icon("globe",14)+"Open Website";body.appendChild(a);
    if(m.scraped&&m.scraped.textContent){var preW=document.createElement("pre");preW.style.cssText="white-space:pre-wrap;font-size:12px;color:var(--mut);max-height:320px;overflow-y:auto;margin-top:10px";preW.textContent=m.scraped.textContent.slice(0,12000);body.appendChild(preW)}
  }else if(m.kind==="image"&&src){var ii=document.createElement("img");ii.src=src;ii.style.cssText="width:100%;border-radius:12px";body.appendChild(ii)}
  else if(m.kind==="video"&&src){var vv=document.createElement("video");vv.src=src;vv.controls=true;vv.preload="metadata";vv.style.width="100%";body.appendChild(vv)}
  else if(m.kind==="audio"&&src){var au=document.createElement("audio");au.src=src;au.controls=true;au.style.width="100%";body.appendChild(au)}
  else if((m.mime==="application/pdf"||/\.pdf$/i.test(m.name||""))&&src){var pf=document.createElement("iframe");pf.src=src;pf.style.cssText="width:100%;height:460px;border:0;border-radius:10px;background:#fff";body.appendChild(pf)}
  else if(m.textPreview){var pre=document.createElement("pre");pre.style.cssText="white-space:pre-wrap;font-size:12px;color:#cbd5e1;max-height:420px;overflow-y:auto;background:rgba(2,6,23,.5);padding:12px;border-radius:10px";pre.textContent=m.textPreview;body.appendChild(pre)}
  else{var pp=document.createElement("p");pp.style.color="var(--mut)";pp.textContent="Attached file ready for AI analysis.";body.appendChild(pp)}
  mo.appendChild(body);back.appendChild(mo);back.onclick=function(e){if(e.target===back)closeModal()};root.appendChild(back);
}
function mdInline(raw){
  var codes=[];
  var s=esc(raw).replace(/`([^`\n]+)`/g,function(_,c){codes.push("<code>"+c+"</code>");return"\x00C"+(codes.length-1)+"\x00"});
  s=s.replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g,function(_,lbl,url){return'<a href="'+url+'" target="_blank" rel="noopener noreferrer">'+lbl+"</a>"});
  s=s.replace(/\*\*\*(.+?)\*\*\*/g,"<b><i>$1</i></b>");
  s=s.replace(/\*\*(.+?)\*\*/g,"<b>$1</b>");
  s=s.replace(/__(.+?)__/g,"<b>$1</b>");
  s=s.replace(/~~(.+?)~~/g,"<del>$1</del>");
  s=s.replace(/(^|[\s(])\*([^*\n]+)\*(?=[\s).,!?:;]|$)/g,"$1<i>$2</i>");
  s=s.replace(/\x00C(\d+)\x00/g,function(_,i){return codes[+i]||""});
  return s;
}
function md(src){
  var text=String(src==null?"":src).replace(/\r\n?/g,"\n");
  var blocks=[];
  text=text.replace(/```([a-zA-Z0-9_+-]*)\n?([\s\S]*?)```/g,function(_,lang,code){
    var l=esc((lang||"code").trim()||"code");
    var clean=code.replace(/\n$/,"");
    var html='<div class="mdCode"><div class="mdCodeHead"><span>'+l+'</span><div class="mdCodeActs"><button type="button" class="mdFoldBtn">Toggle</button><button type="button" class="mdCopyBtn">Copy</button></div></div><pre><code>'+esc(clean)+"</code></pre></div>";
    blocks.push(html);
    return"\n\x00B"+(blocks.length-1)+"\x00\n";
  });
  var lines=text.split("\n"),out=[],i=0;
  var flushPara=function(buf){if(buf.length){out.push("<p>"+buf.map(mdInline).join("<br>")+"</p>");buf.length=0}};
  var pbuf=[];
  while(i<lines.length){
    var ln=lines[i];
    var mBlk=ln.trim().match(/^\x00B(\d+)\x00$/);
    if(mBlk){flushPara(pbuf);out.push(blocks[+mBlk[1]]||"");i++;continue}
    if(!ln.trim()){flushPara(pbuf);i++;continue}
    if(/^(-{3,}|\*{3,}|_{3,})$/.test(ln.trim())){flushPara(pbuf);out.push("<hr>");i++;continue}
    var mH=ln.match(/^(#{1,4})\s+(.+)$/);
    if(mH){flushPara(pbuf);var lvl=mH[1].length;out.push("<h"+lvl+">"+mdInline(mH[2].trim())+"</h"+lvl+">");i++;continue}
    if(/^>\s?/.test(ln)){
      flushPara(pbuf);
      var q=[];
      while(i<lines.length&&/^>\s?/.test(lines[i])){q.push(mdInline(lines[i].replace(/^>\s?/,"")));i++}
      out.push("<blockquote>"+q.join("<br>")+"</blockquote>");
      continue;
    }
    if(ln.indexOf("|")>=0&&i+1<lines.length&&/^\s*\|?[\s:-]+\|[\s|:-]*$/.test(lines[i+1])){
      flushPara(pbuf);
      var splitRow=function(r){return r.trim().replace(/^\|/,"").replace(/\|$/,"").split("|").map(function(c){return mdInline(c.trim())})};
      var heads=splitRow(ln);
      i+=2;
      var rows=[];
      while(i<lines.length&&lines[i].trim()&&lines[i].indexOf("|")>=0){rows.push(splitRow(lines[i]));i++}
      out.push('<div class="mdTableWrap"><table class="mdTable"><thead><tr>'+heads.map(function(h){return"<th>"+h+"</th>"}).join("")+"</tr></thead><tbody>"+rows.map(function(r){return"<tr>"+r.map(function(c){return"<td>"+c+"</td>"}).join("")+"</tr>"}).join("")+"</tbody></table></div>");
      continue;
    }
    if(/^\s*[-*+]\s+/.test(ln)){
      flushPara(pbuf);
      var ul=[];
      while(i<lines.length&&/^\s*[-*+]\s+/.test(lines[i])){ul.push("<li>"+mdInline(lines[i].replace(/^\s*[-*+]\s+/,""))+"</li>");i++}
      out.push("<ul>"+ul.join("")+"</ul>");
      continue;
    }
    if(/^\s*\d+\.\s+/.test(ln)){
      flushPara(pbuf);
      var ol=[];
      while(i<lines.length&&/^\s*\d+\.\s+/.test(lines[i])){ol.push("<li>"+mdInline(lines[i].replace(/^\s*\d+\.\s+/,""))+"</li>");i++}
      out.push("<ol>"+ol.join("")+"</ol>");
      continue;
    }
    pbuf.push(ln);
    i++;
  }
  flushPara(pbuf);
  return out.join("");
}
document.addEventListener("click",function(e){
  var btn=e.target&&e.target.closest?e.target.closest(".mdCopyBtn,.mdFoldBtn"):null;
  if(!btn)return;
  var box=btn.closest(".mdCode");
  if(!box)return;
  if(btn.classList.contains("mdFoldBtn")){box.classList.toggle("folded");return}
  var code=box.querySelector("pre code");
  if(code){copyText(code.textContent||"")}
});
var activeStreams={};
var activeJobId=null;
function setSendBtnState(busy){
  sending=busy;
  var sb=document.getElementById("sendBtn");
  if(sb){
    sb.disabled=false;
    sb.classList.toggle("stop",busy);
    sb.title=busy?"Stop streaming":"Send";
    sb.innerHTML=icon(busy?"x":"send",17);
  }
  var led=document.getElementById("aiDotLedEl"),dots=document.getElementById("aiDotsEl");
  if(led)led.classList.toggle("hidden",!!busy);
  if(dots)dots.classList.toggle("hidden",!busy);
  if(aiStatusEl)aiStatusEl.textContent=busy?"":"Ready";
}
function describeTimelineOp(o){
  if(!o||!o.op)return"Edit timeline";
  if(o.op==="split_clip")return"Split clip at "+fmtHund(+o.atSec||0);
  if(o.op==="trim_clip")return"Trim clip ("+(o.dur!=null?(+o.dur).toFixed(1)+"s":"adjust")+")";
  if(o.op==="move_clip")return"Move clip to "+fmtHund(+o.start||0)+(o.track?" on "+o.track:"");
  if(o.op==="delete_clip")return"Delete clip";
  if(o.op==="duplicate_clip")return"Duplicate clip";
  if(o.op==="update_clip")return"Update clip properties"+(o.fx&&o.fx!=="none"?" ("+o.fx+")":"");
  if(o.op==="add_text")return'Add text "'+String(o.text||"").slice(0,32)+'" at '+fmtHund(+o.start||0);
  if(o.op==="add_effect")return"Add effect "+(o.fx||"glow")+" at "+fmtHund(+o.start||0);
  if(o.op==="add_filter")return"Add filter "+(o.fx||"warm")+" at "+fmtHund(+o.start||0);
  if(o.op==="add_video_track")return"Add new Video layer";
  if(o.op==="set_aspect")return"Set aspect ratio to "+(o.aspect||"16:9");
  if(o.op==="seek")return"Seek playhead to "+fmtHund(+o.atSec||0);
  return String(o.op);
}
function renderConfirmCardDom(p,msg,wrap){
  wrap.innerHTML="";
  if(!msg.pendingConfirm||msg.done)return;
  var cf=msg.pendingConfirm;
  var card=document.createElement("div");card.className="aiConfirmCard";
  var hd=document.createElement("div");hd.className="aiConfirmHead";
  hd.innerHTML=icon("spark",14)+"<span>"+esc(cf.summary||"Confirm proposed edits")+"</span>";
  card.appendChild(hd);
  if(Array.isArray(cf.ops)&&cf.ops.length){
    var ul=document.createElement("ul");ul.className="aiConfirmList";
    cf.ops.slice(0,8).forEach(function(o){var li=document.createElement("li");li.textContent=describeTimelineOp(o);ul.appendChild(li)});
    if(cf.ops.length>8){var li2=document.createElement("li");li2.textContent="+"+(cf.ops.length-8)+" more edit(s)";ul.appendChild(li2)}
    card.appendChild(ul);
  }
  var btns=document.createElement("div");btns.className="aiConfirmBtns";
  var ap=document.createElement("button");ap.className="btn btn-primary btn-sm";ap.innerHTML=icon("check",13)+"<span>Apply &amp; Continue</span>";
  var sk=document.createElement("button");sk.className="btn btn-ghost btn-sm";sk.innerHTML=icon("x",13)+"<span>Skip</span>";
  var sendDecision=async function(approved){
    ap.disabled=true;sk.disabled=true;
    try{
      await AI.confirmJob(msg.jobId,cf.batchId,approved);
      msg.pendingConfirm=null;
      p.updated=now();save();
      updateStreamUI(p,msg);
    }catch(e){
      ap.disabled=false;sk.disabled=false;
      toast("Could not send decision");
    }
  };
  ap.onclick=function(){sendDecision(true)};
  sk.onclick=function(){sendDecision(false)};
  btns.appendChild(ap);btns.appendChild(sk);
  card.appendChild(btns);
  wrap.appendChild(card);
}
function renderPromptCardDom(p,msg,wrap){
  var pr=msg.pendingPrompt;
  if(!pr||msg.done){
    wrap.dataset.promptId="";
    wrap.innerHTML="";
    return;
  }
  // Avoid clobbering active radio/checkbox/text inputs while SSE ticks stream in
  if(wrap.dataset.promptId===pr.promptId&&wrap.firstChild)return;
  wrap.dataset.promptId=pr.promptId;
  wrap.innerHTML="";
  if(!msg._promptDraft||msg._promptDraftId!==pr.promptId){
    msg._promptDraft={};
    msg._promptDraftId=pr.promptId;
  }
  var draft=msg._promptDraft;
  var card=document.createElement("div");card.className="aiPromptCard";
  var hd=document.createElement("div");hd.className="aiPromptHead";
  hd.innerHTML=icon("spark",16)+'<div><div class="aiPromptTitle">'+esc(pr.title||"Choose your preferences")+'</div>'+(pr.subtitle?'<div class="aiPromptSub">'+esc(pr.subtitle)+'</div>':"")+'</div>';
  card.appendChild(hd);

  var qs=Array.isArray(pr.questions)?pr.questions:[];
  qs.forEach(function(q){
    var qBox=document.createElement("div");qBox.className="aiPromptQ";
    var qType=q.type==="multi"?"multi":(q.type==="text"?"text":"single");
    var tagTxt=qType==="multi"?"Multi-select":(qType==="text"?"Input":"Choose one");
    var qLbl=document.createElement("div");qLbl.className="aiPromptQLabel";
    qLbl.innerHTML='<span>'+esc(q.label||q.id)+'</span><span class="aiPromptQTag">'+tagTxt+'</span>';
    qBox.appendChild(qLbl);

    var opts=Array.isArray(q.options)?q.options:[];
    if(qType!=="text"&&opts.length){
      var optRow=document.createElement("div");optRow.className="aiPromptOpts";
      opts.forEach(function(opt){
        var b=document.createElement("button");b.type="button";b.className="aiPromptOpt";b.textContent=opt;
        var isSel=function(){
          if(qType==="multi")return Array.isArray(draft[q.id])&&draft[q.id].indexOf(opt)>=0;
          return draft[q.id]===opt;
        };
        if(isSel())b.classList.add("sel");
        b.onclick=function(){
          if(qType==="multi"){
            var arr=Array.isArray(draft[q.id])?draft[q.id].slice():[];
            var ix=arr.indexOf(opt);
            if(ix>=0)arr.splice(ix,1);else arr.push(opt);
            draft[q.id]=arr;
            b.classList.toggle("sel",arr.indexOf(opt)>=0);
          }else{
            draft[q.id]=opt;
            optRow.querySelectorAll(".aiPromptOpt").forEach(function(el){el.classList.remove("sel")});
            b.classList.add("sel");
          }
        };
        optRow.appendChild(b);
      });
      qBox.appendChild(optRow);
    }

    if(qType==="text"||q.allowCustom){
      var inp=document.createElement("input");inp.type="text";inp.className="aiPromptCustom";
      inp.placeholder=q.placeholder||(qType==="text"?"Type your answer...":"Or enter a custom note / preference (optional)");
      inp.value=qType==="text"?String(draft[q.id]||""):String(draft[q.id+"_custom"]||"");
      inp.oninput=function(){
        if(qType==="text")draft[q.id]=inp.value;
        else draft[q.id+"_custom"]=inp.value;
      };
      qBox.appendChild(inp);
    }
    card.appendChild(qBox);
  });

  var btns=document.createElement("div");btns.className="aiPromptBtns";
  var subB=document.createElement("button");subB.type="button";subB.className="btn btn-primary btn-sm";
  subB.innerHTML=icon("check",13)+"<span>Submit &amp; Continue</span>";
  var skipB=document.createElement("button");skipB.type="button";skipB.className="btn btn-ghost btn-sm";
  skipB.innerHTML=icon("spark",13)+"<span>Skip — Let AI Decide</span>";

  var sendPrompt=async function(skipped){
    subB.disabled=true;skipB.disabled=true;
    var answers={};
    if(!skipped){
      qs.forEach(function(q){
        var val=draft[q.id];
        var custom=String(draft[q.id+"_custom"]||"").trim();
        if(q.type==="multi"){
          var arr=Array.isArray(val)?val.slice():[];
          if(custom)arr.push(custom);
          if(arr.length)answers[q.id]=arr;
        }else if(q.type==="text"){
          if(String(val||"").trim())answers[q.id]=String(val).trim();
        }else{
          if(val&&custom)answers[q.id]=val+" (Note: "+custom+")";
          else if(custom)answers[q.id]=custom;
          else if(val)answers[q.id]=val;
        }
      });
    }
    try{
      await AI.respondJob(msg.jobId,pr.promptId,answers,skipped);
      msg.pendingPrompt=null;
      wrap.dataset.promptId="";
      p.updated=now();save();
      updateStreamUI(p,msg);
    }catch(e){
      subB.disabled=false;skipB.disabled=false;
      toast("Could not send response");
    }
  };
  subB.onclick=function(){sendPrompt(false)};
  skipB.onclick=function(){sendPrompt(true)};
  btns.appendChild(skipB);btns.appendChild(subB);
  card.appendChild(btns);
  wrap.appendChild(card);
}
function renderToolChipsHtml(tools){
  if(!tools||!tools.length)return "";
  return tools.map(function(t){
    var st=t.status||"running";
    var ico=st==="done"?"check":(st==="error"?"x":"spark");
    return '<span class="toolChip '+esc(st)+'">'+icon(ico,11)+'<span>'+esc(t.label||t.name)+(t.detail?' · '+esc(String(t.detail).slice(0,55)):"")+'</span></span>';
  }).join("");
}
function renderArtifactsDom(p,msg,wrap){
  wrap.innerHTML="";
  if(!msg.artifacts||!msg.artifacts.length)return;
  msg.artifacts.forEach(function(art){
    var card=document.createElement("div");card.className="aiArtCard";
    if(art.kind==="image"){
      var im=document.createElement("img");im.src=art.localUrl||art.url;im.alt=art.name||"Generated image";card.appendChild(im);
    }else if(art.kind==="video"){
      var vv=document.createElement("video");vv.controls=true;vv.preload="metadata";vv.playsInline=true;if(art.thumbnail)vv.poster=art.thumbnail;vv.src=art.localUrl||art.url;card.appendChild(vv);
    }else if(art.kind==="audio"){
      var au=document.createElement("audio");au.controls=true;au.src=art.localUrl||art.url;card.appendChild(au);
    }
    var ft=document.createElement("div");ft.className="aiArtFoot";
    var lbl=document.createElement("span");
    lbl.textContent=(art.name||art.kind)+(art.duration?" · "+fmtMS(art.duration):"")+(art.voice?" · "+art.voice:"");
    ft.appendChild(lbl);
    var addB=document.createElement("button");addB.className="miniIconBtn";
    addB.innerHTML=icon("plus",11)+"<span>Add to Timeline</span>";
    addB.onclick=async function(){
      await ensureArtifactInProject(p,art,true);
      toast("Added "+(art.name||art.kind)+" to timeline");
    };
    ft.appendChild(addB);
    card.appendChild(ft);
    wrap.appendChild(card);
  });
}
function renderSourcesDom(msg,wrap){
  wrap.innerHTML="";
  if(!msg.sources||!msg.sources.length){wrap.style.display="none";return}
  wrap.style.display="";
  msg.sources.forEach(function(sr){
    var a=document.createElement("a");a.className="srcChip";a.href=sr.url;a.target="_blank";a.rel="noopener noreferrer";
    a.innerHTML=icon("globe",12)+"<span>"+esc(sr.title||sr.url)+"</span>";
    wrap.appendChild(a);
  });
}
function renderMessages(){
  var p=active();messagesEl.innerHTML="";if(!p)return;
  if(!p.messages.length){var e=document.createElement("div");e.className="empty";e.textContent="Ask AI to watch your video, import YouTube (>30m), scrape websites, read PDFs/docs, listen & transcribe in any language, clone a voice, generate visuals, or edit your timeline.";messagesEl.appendChild(e);return}
  var last=-1;for(var i=p.messages.length-1;i>=0;i--)if(p.messages[i].role==="ai"&&p.messages[i].done){last=i;break}
  p.messages.forEach(function(msg,idx){
    var row=document.createElement("div");row.className="msgRow "+msg.role;
    var d=document.createElement("div");d.className="msg "+msg.role;
    if(msg.role==="user"){
      var b=document.createElement("div");b.className="bodyMd";b.textContent=msg.text||"";d.appendChild(b);
      if(msg.media&&msg.media.length){
        var at=document.createElement("div");at.className="msgAttGrid";
        msg.media.forEach(function(m){at.appendChild(renderMediaCardEl(m))});
        d.appendChild(at);
      }
      var meta=document.createElement("div");meta.className="msgMeta";
      var tm=document.createElement("span");tm.textContent=fmtTime(msg.t||now());meta.appendChild(tm);
      var cp=document.createElement("button");cp.className="miniIconBtn";cp.innerHTML=icon("copy",12)+"<span>Copy</span>";cp.onclick=function(){copyText(msg.text||"")};meta.appendChild(cp);d.appendChild(meta);
    }else{
      var hasThought=!!(msg.thoughtText&&msg.thoughtText.trim());
      var hasTools=!!(msg.tools&&msg.tools.length);
      var showThink=!msg.done||hasThought||hasTools;
      if(showThink){
        var det=document.createElement("details");det.className="think";det.dataset.msgThink=msg.id;
        if(!msg.done)det.open=true;
        var sm=document.createElement("summary");
        var secTxt=msg.done?((msg.seconds||0).toFixed(1)+"s"):(Math.max(0.1,(now()-(msg.startedAt||msg.t||now()))/1000).toFixed(1)+"s");
        sm.innerHTML=(!msg.done?'<span class="aiDots"><i></i><i></i><i></i></span>':icon("spark",14))+
          '<span data-think-title="'+esc(msg.id)+'">'+(msg.done?"Thought process":(msg.pendingPrompt?"Waiting for your input":(msg.pendingConfirm?"Waiting for your confirmation":"Thinking")))+'</span>'+
          '<span class="secBadge" data-think-sec="'+esc(msg.id)+'">'+esc(secTxt)+'</span>';
        det.appendChild(sm);
        var tb=document.createElement("div");tb.className="thinkBody";tb.dataset.msgThoughtBody=msg.id;
        tb.style.display=hasThought?"":"none";
        if(hasThought)tb.innerHTML=md(msg.thoughtText);
        det.appendChild(tb);
        var tc=document.createElement("div");tc.className="toolChips";tc.dataset.msgTools=msg.id;
        if(hasTools)tc.innerHTML=renderToolChipsHtml(msg.tools);
        det.appendChild(tc);
        d.appendChild(det);
      }
      var bb=document.createElement("div");bb.className=msg.error?"msgErr":"bodyMd";bb.dataset.msgBody=msg.id;
      bb.innerHTML=msg.text?md(msg.text):(!msg.done&&!hasThought&&!msg.pendingConfirm&&!msg.pendingPrompt?'<div class="aiLiveRow"><span class="aiDots"><i></i><i></i><i></i></span></div>':"");
      d.appendChild(bb);
      var prWrap=document.createElement("div");prWrap.dataset.msgPrompt=msg.id;
      renderPromptCardDom(p,msg,prWrap);
      d.appendChild(prWrap);
      var cfWrap=document.createElement("div");cfWrap.dataset.msgConfirm=msg.id;
      renderConfirmCardDom(p,msg,cfWrap);
      d.appendChild(cfWrap);
      var artWrap=document.createElement("div");artWrap.className="aiArtifacts";artWrap.dataset.msgArtifacts=msg.id;
      renderArtifactsDom(p,msg,artWrap);
      d.appendChild(artWrap);
      var scWrap=document.createElement("div");scWrap.className="srcChips";scWrap.dataset.msgSources=msg.id;
      renderSourcesDom(msg,scWrap);
      d.appendChild(scWrap);
      var m2=document.createElement("div");m2.className="msgMeta";
      var t2=document.createElement("span");t2.textContent=fmtTime(msg.t||now());m2.appendChild(t2);
      var cp2=document.createElement("button");cp2.className="miniIconBtn";cp2.innerHTML=icon("copy",12)+"<span>Copy</span>";cp2.onclick=function(){copyText(msg.text||"")};m2.appendChild(cp2);
      if(msg.done&&idx===last){
        var rg=document.createElement("button");rg.className="miniIconBtn";rg.innerHTML=icon("regen",12)+"<span>Regenerate</span>";rg.onclick=function(){regenerate()};m2.appendChild(rg);
      }
      d.appendChild(m2);
    }
    if(msg.role==="ai"){var av=document.createElement("div");av.className="avatar";av.innerHTML=icon("spark",16);row.appendChild(av)}
    row.appendChild(d);messagesEl.appendChild(row);
  });
  messagesEl.scrollTop=messagesEl.scrollHeight;
}
function updateStreamUI(p,msg){
  var elBody=messagesEl.querySelector('[data-msg-body="'+msg.id+'"]');
  if(!elBody){renderMessages();return}
  var hasThought=!!(msg.thoughtText&&msg.thoughtText.trim());
  elBody.className=msg.error?"msgErr":"bodyMd";
  elBody.innerHTML=msg.text?md(msg.text):(!msg.done&&!hasThought&&!msg.pendingConfirm&&!msg.pendingPrompt?'<div class="aiLiveRow"><span class="aiDots"><i></i><i></i><i></i></span></div>':"");
  var tb=messagesEl.querySelector('[data-msg-thought-body="'+msg.id+'"]');
  if(tb){
    if(hasThought){
      tb.style.display="";
      tb.innerHTML=md(msg.thoughtText);
      tb.scrollTop=tb.scrollHeight;
    }
  }
  var tt=messagesEl.querySelector('[data-think-title="'+msg.id+'"]');
  if(tt){
    tt.textContent=msg.done?"Thought process":(msg.pendingPrompt?"Waiting for your input":(msg.pendingConfirm?"Waiting for your confirmation":"Thinking"));
  }
  var ts=messagesEl.querySelector('[data-think-sec="'+msg.id+'"]');
  if(ts){
    var sec=msg.done?(msg.seconds||0):Math.max(0.1,(now()-(msg.startedAt||msg.t||now()))/1000);
    ts.textContent=sec.toFixed(1)+"s";
  }
  var tc=messagesEl.querySelector('[data-msg-tools="'+msg.id+'"]');
  if(tc)tc.innerHTML=renderToolChipsHtml(msg.tools);
  var pw=messagesEl.querySelector('[data-msg-prompt="'+msg.id+'"]');
  if(pw)renderPromptCardDom(p,msg,pw);
  var cf=messagesEl.querySelector('[data-msg-confirm="'+msg.id+'"]');
  if(cf)renderConfirmCardDom(p,msg,cf);
  var aw=messagesEl.querySelector('[data-msg-artifacts="'+msg.id+'"]');
  if(aw)renderArtifactsDom(p,msg,aw);
  var sw=messagesEl.querySelector('[data-msg-sources="'+msg.id+'"]');
  if(sw)renderSourcesDom(msg,sw);
  if(!msg.pendingPrompt)messagesEl.scrollTop=messagesEl.scrollHeight;
}
async function ensureArtifactInProject(p,art,addToTimelineNow){
  if(!p||!art)return null;
  var existing=(p.media||[]).find(function(x){return x.artifactId===art.id});
  if(!existing){
    var mid=uid();
    var blob=null;
    // For video artifacts (e.g. >30m YouTube downloads), stream directly via Range-enabled art.url!
    if(art.kind!=="video"){
      try{
        var r=await fetch(art.url);
        if(r.ok)blob=await r.blob();
      }catch(e){}
      if(blob){
        await MediaDB.put(mid,blob);
        try{
          var bu=URL.createObjectURL(blob);
          MEDIA_URLS[mid]=bu;
          art.localUrl=bu;
        }catch(e){}
      }
    }
    existing={
      id:mid,artifactId:art.id,kind:art.kind,name:art.name||art.kind,
      size:blob?blob.size:0,mime:art.mimeType||(art.kind==="video"?"video/mp4":art.kind==="audio"?"audio/wav":"image/png"),
      url:art.url||"",
      dur:art.duration||art.dur||(art.kind==="audio"?4:art.kind==="video"?10:4),
      thumbUrl:art.thumbnail||(art.kind==="image"?(art.localUrl||art.url):""),
      youtubeId:art.youtubeId||""
    };
    p.media.unshift(existing);
    p.updated=now();save();
  }
  if(art.replaceClipId&&p.editor&&Array.isArray(p.editor.clips)){
    var targetClip=p.editor.clips.find(function(c){return c.id===art.replaceClipId});
    if(targetClip){
      if(activeId===p.id)edPushHist();
      targetClip.mediaId=existing.id;
      targetClip.kind=existing.kind;
      targetClip.name=existing.name||targetClip.name;
      targetClip.src="";
      p.updated=now();save();
      if(activeId===p.id)renderEditor();
      toast("Replaced clip visual with AI image");
      return existing;
    }
  }
  if(addToTimelineNow&&activeId===p.id){
    if(art.kind==="audio"){
      var E=ed();
      var nc={id:uid(),kind:"audio",mediaId:existing.id,src:"",name:(art.voice?art.voice+": ":"")+(art.text||art.name||"AI Voice").slice(0,26),start:art.start!=null?art.start:edPlay.t,dur:art.duration||existing.dur||4,text:art.text||"",x:50,y:90,scale:100};
      E.clips.push(normLayer(nc));edPushHist();E.sel=nc.id;edActiveLane="A1";p.updated=now();save();renderEditor();
    }else{
      addLayerFromMedia(existing.id,{x:50,y:50,start:art.start!=null?art.start:edPlay.t,dur:art.dur||existing.dur||4,track:art.track||"V1"});
    }
  }
  return existing;
}
function clipRangesOverlap(aS,aD,bS,bD){aS=+aS||0;aD=Math.max(0.05,+aD||0);bS=+bS||0;bD=Math.max(0.05,+bD||0);return aS<bS+bD-1e-6&&bS<aS+aD-1e-6}
function edDragCap(skipId,ownEnd){var cap=+ownEnd||0;try{edLayers().forEach(function(x){if(!x||x.id===skipId)return;var e=(+x.start||0)+(+x.dur||0);if(e>cap)cap=e})}catch(e){}return Math.round(cap*10)/10}
function clipSrcDur(c){try{var m=clipMedia(c);var d=m?+m.dur:0;return d>0?d:0}catch(e){return 0}}
function clipSrcMaxDur(c,off){var sd=clipSrcDur(c);if(!(sd>0))return 0;if(c.kind!=="video"&&c.kind!=="audio")return 0;var rate=Math.max(0.1,Math.min(100,+c.speed||1));return Math.max(0.2,Math.round(((sd-(+off||0))/rate)*10)/10)}
function freeSpotOnLane(clips,laneId,start,dur,skipId){start=Math.max(0,+start||0);dur=Math.max(0.2,+dur||0);for(var guard=0;guard<80;guard++){var hit=null;for(var i=0;i<clips.length;i++){var c=clips[i];if(!c||c.id===skipId)continue;if(laneIdForClip(c)!==laneId)continue;var s=+c.start||0,e=s+(+c.dur||0);if(start<e-1e-6&&s<start+dur-1e-6){hit=c;break}}if(!hit)return Math.round(start*100)/100;start=Math.round(((+hit.start||0)+(+hit.dur||0))*100)/100}return Math.round(start*100)/100}
function ensureVideoTrackDown(E){if(!Array.isArray(E.videoTracks)||!E.videoTracks.length)E.videoTracks=["V1"];var n=2;while(E.videoTracks.indexOf("V"+n)>=0)n++;var nid="V"+n;E.videoTracks.push(nid);return nid}
function aiPlaceClip(E,mc){var lane=laneIdForClip(mc);var free=freeSpotOnLane(E.clips,lane,+mc.start||0,+mc.dur||0,mc.id);var shift=free-(+mc.start||0);if((lane==="V1"||/^V\d+$/.test(lane)||lane==="OV")&&shift>Math.max(8,(+mc.dur||0)*1.5)){var nid=ensureVideoTrackDown(E);if(mc.kind==="overlay"){mc.track="overlay"}else{if(mc.kind==="overlay")mc.kind="video";mc.track=nid}lane=laneIdForClip(mc);mc.start=freeSpotOnLane(E.clips,lane,+mc.start||0,+mc.dur||0,mc.id)}else{mc.start=free}return laneIdForClip(mc)}
function applyAiTimelineOps(p,msg,batch){
  if(!p||!batch||!batch.id||!Array.isArray(batch.ops))return;
  if(!Array.isArray(msg.appliedOpIds))msg.appliedOpIds=[];
  if(msg.appliedOpIds.indexOf(batch.id)>=0)return;
  msg.appliedOpIds.push(batch.id);
  if(!p.editor)p.editor={clips:[],sel:null,aspect:"16:9",videoTracks:["V1"]};
  var E=p.editor;
  if(!Array.isArray(E.clips))E.clips=[];
  E.clips.forEach(normLayer);
  if(activeId===p.id)edPushHist();
  var findClip=function(id){
    if(id){for(var i=0;i<E.clips.length;i++)if(E.clips[i].id===id)return E.clips[i]}
    if(E.sel){for(var j=0;j<E.clips.length;j++)if(E.clips[j].id===E.sel)return E.clips[j]}
    return E.clips[0]||null;
  };
  var findMedia=function(mid){
    if(!mid)return null;
    return (p.media||[]).find(function(x){return x.id===mid||x.artifactId===mid})||null;
  };
  batch.ops.forEach(function(op){
    if(!op||!op.op)return;
    var kind=op.op;
    if(kind==="add_video_track"){
      if(!Array.isArray(E.videoTracks)||!E.videoTracks.length)E.videoTracks=["V1"];
      var maxN=1;E.videoTracks.forEach(function(id){var m=String(id).match(/^V(\d+)$/);if(m&&+m[1]>maxN)maxN=+m[1]});
      var nid="V"+(maxN+1);E.videoTracks.push(nid);edActiveLane=nid;
    }else if(kind==="delete_video_track"&&op.track&&op.track!=="V1"){
      if(Array.isArray(E.videoTracks))E.videoTracks=E.videoTracks.filter(function(t){return t!==op.track});
      E.clips=E.clips.filter(function(c){return c.track!==op.track});
    }else if(kind==="add_media"){
      var pm=findMedia(op.mediaId);if(!pm)return;
      var trk=op.track||(pm.kind==="audio"?"A1":"V1");
      if(/^V\d+$/.test(trk)){if(!Array.isArray(E.videoTracks))E.videoTracks=["V1"];if(E.videoTracks.indexOf(trk)<0)E.videoTracks.push(trk)}
      var mc={id:uid(),kind:pm.kind,mediaId:pm.id,src:"",name:op.name||pm.name||pm.kind,track:trk,start:op.start!=null?Math.max(0,+op.start):edTotal(),dur:op.dur!=null?Math.max(0.2,+op.dur):(pm.dur||4),mediaOffset:op.mediaOffset!=null?Math.max(0,+op.mediaOffset):0,x:op.x!=null?+op.x:50,y:op.y!=null?+op.y:50,scale:op.scale!=null?+op.scale:100,opacity:op.opacity!=null?+op.opacity:100,speed:op.speed!=null?+op.speed:1,mask:op.mask||"none",transition:op.transition||"cut",fx:op.fx||"none"};
      edActiveLane=aiPlaceClip(E,mc);
      E.clips.push(normLayer(mc));E.sel=mc.id;
    }else if(kind==="replace_clip_media"){
      var rc=findClip(op.clipId),rm=findMedia(op.mediaId);
      if(!rc||!rm)return;
      rc.mediaId=rm.id;rc.kind=rm.kind;rc.src="";rc.name=op.name||rm.name||rc.name;
      if(op.mediaOffset!=null)rc.mediaOffset=Math.max(0,+op.mediaOffset);
    }else if(kind==="set_aspect"&&op.aspect&&ED_ASPECTS[op.aspect]){
      E.aspect=op.aspect;
    }else if(kind==="seek"&&op.time!=null&&activeId===p.id){
      edSeek(+op.time||0,true);
    }else if(kind==="split_clip"){
      var c=findClip(op.clipId);if(!c)return;
      var t=op.atTime!=null?+op.atTime:edPlay.t;
      var origS=+c.start||0,origD=+c.dur||0,rate=Math.max(0.1,Math.min(100,+c.speed||1));
      if(t<=origS+0.05||t>=origS+origD-0.05)return;
      var splitAt=Math.round(t*100)/100;
      var leftDur=Math.max(0.05,Math.round((splitAt-origS)*100)/100);
      var rightDur=Math.max(0.05,Math.round((origS+origD-splitAt)*100)/100);
      var sec=JSON.parse(JSON.stringify(c));
      sec.id=uid();sec.name=(c.name||"clip")+" (2)";sec.start=splitAt;sec.dur=rightDur;
      sec.mediaOffset=Math.round(((+c.mediaOffset||0)+leftDur*rate)*1000)/1000;
      c.dur=leftDur;E.clips.push(normLayer(sec));E.sel=sec.id;
    }else if(kind==="trim_clip"){
      var c2=findClip(op.clipId);if(!c2)return;
      if(op.start!=null)c2.start=Math.max(0,Math.round(+op.start*100)/100);
      if(op.dur!=null)c2.dur=Math.max(0.2,Math.round(+op.dur*100)/100);
      if(op.mediaOffset!=null)c2.mediaOffset=Math.max(0,Math.round(+op.mediaOffset*100)/100);
      (function(){var nl2=laneIdForClip(c2),ns2=freeSpotOnLane(E.clips,nl2,c2.start,c2.dur,c2.id);if(ns2>(+c2.start||0)+1e-6){var end2=(+c2.start||0)+(+c2.dur||0);c2.start=ns2;c2.dur=Math.max(0.2,Math.round((end2-ns2)*10)/10)}})();
    }else if(kind==="move_clip"){
      var c3=findClip(op.clipId);if(!c3)return;
      if(op.start!=null)c3.start=Math.max(0,Math.round(+op.start*100)/100);
      if(op.track){
        c3.track=op.track;
        if(/^V\d+$/.test(op.track)){
          if(!Array.isArray(E.videoTracks))E.videoTracks=["V1"];
          if(E.videoTracks.indexOf(op.track)<0)E.videoTracks.push(op.track);
        }
      }
      c3.start=freeSpotOnLane(E.clips,laneIdForClip(c3),c3.start,c3.dur,c3.id);
    }else if(kind==="delete_clip"){
      var c4=findClip(op.clipId);if(!c4)return;
      E.clips=E.clips.filter(function(x){return x.id!==c4.id});
      if(E.sel===c4.id)E.sel=null;
    }else if(kind==="duplicate_clip"){
      var c5=findClip(op.clipId);if(!c5)return;
      var dup=JSON.parse(JSON.stringify(c5));dup.id=uid();dup.name=(c5.name||"clip")+" copy";
      dup.start=op.start!=null?Math.max(0,+op.start):Math.round(((+c5.start||0)+(+c5.dur||0))*10)/10;
      dup.start=freeSpotOnLane(E.clips,laneIdForClip(dup),dup.start,dup.dur,dup.id);
      E.clips.push(normLayer(dup));E.sel=dup.id;
    }else if(kind==="update_clip"){
      var c6=findClip(op.clipId);if(!c6)return;
      ["speed","volume","opacity","scale","x","y","rotation","fadeIn","fadeOut","brightness","contrast","saturate","blur","brilliance","sharpen","clarity","graphs","highlights","shadows","whites","blacks","temp","hueAdj","fadeAdj","vignette","grainAdj","hslH","hslS","hslL","fontSize","cropL","cropT","cropR","cropB","fxSpeed","fxRange"].forEach(function(k){
        if(op[k]!=null&&!isNaN(+op[k]))c6[k]=+op[k];
      });
      ["flipH","flipV"].forEach(function(k){if(op[k]!=null)c6[k]=!!op[k]});
      if(op.cropAspect!=null)c6.cropAspect=String(op.cropAspect);
      ["fx","mask","transition","text","color","textBg","name","track"].forEach(function(k){if(op[k]!=null)c6[k]=String(op[k])});
    }else if(kind==="add_text"){
      var tc={id:uid(),kind:"text",src:"",name:"caption",start:Math.max(0,+op.start||0),dur:Math.max(0.6,+op.dur||3),text:String(op.text||"Caption"),x:op.x!=null?+op.x:50,y:op.y!=null?+op.y:82,scale:100,fontSize:op.fontSize!=null?+op.fontSize:28,color:op.color||"#ffffff",textBg:op.textBg!=null?op.textBg:"rgba(2,6,23,.72)",fadeIn:op.fadeIn!=null?+op.fadeIn:0,fadeOut:op.fadeOut!=null?+op.fadeOut:0};
      tc.start=freeSpotOnLane(E.clips,"T1",tc.start,tc.dur,tc.id);
      E.clips.push(normLayer(tc));E.sel=tc.id;edActiveLane="T1";
    }else if(kind==="add_effect"||kind==="add_filter"){
      var fk=kind==="add_filter"?"filter":"effect";
      var fc={id:uid(),kind:fk,src:"",name:op.name||op.fx||fk,start:Math.max(0,+op.start||0),dur:Math.max(0.5,+op.dur||3),fx:op.fx||"glow",x:50,y:50,scale:100};
      fc.start=freeSpotOnLane(E.clips,fk==="filter"?"ADJ":"FX",fc.start,fc.dur,fc.id);
      E.clips.push(normLayer(fc));E.sel=fc.id;edActiveLane=fk==="filter"?"ADJ":"FX";
    }
  });
  p.updated=now();save();
  if(activeId===p.id){renderEditor()}
  toast(batch.summary||"AI updated timeline");
}
function applyAiVoiceProfile(msg,profile){
  if(!profile||!profile.id)return;
  if(!Array.isArray(msg.appliedVoiceIds))msg.appliedVoiceIds=[];
  if(msg.appliedVoiceIds.indexOf(profile.id)>=0)return;
  msg.appliedVoiceIds.push(profile.id);
  if(!Array.isArray(DB.clonedVoices))DB.clonedVoices=[];
  if(!DB.clonedVoices.some(function(v){return v.id===profile.id})){
    DB.clonedVoices.unshift(profile);
    save();
    toast('Cloned voice saved: "'+profile.name+'"');
    if(edActiveSub==="voiceover")renderToolOverlay();
  }
}
function paintProfileBtn(){try{var signed=!!(typeof Cloud!=="undefined"&&Cloud&&Cloud.getUid&&Cloud.getUid());var b=document.getElementById("hmProfileBtn");if(b)b.classList.toggle("signed",signed);var d=document.getElementById("hmProfileDot");if(d)d.classList.toggle("hidden",signed)}catch(e){}}
function openProfile(){
  var signed=!!(typeof Cloud!=="undefined"&&Cloud&&Cloud.getUid&&Cloud.getUid());
  if(signed){showAppPage("profile")}else{openProfileModal("signin")}
}
function openProfileModal(mode,presetEmail){
  mode=(mode==="reset")?"reset":"signin";
  var signed=!!(typeof Cloud!=="undefined"&&Cloud&&Cloud.getUid&&Cloud.getUid());
  var w=document.createElement("div");
  var st=document.createElement("div");st.className="apiBadge "+(signed?"ok":"bad");
  var uid=signed?Cloud.getUid():"";
  st.innerHTML='<span class="dot"></span><span><b>'+esc(signed?("Signed in ("+uid.slice(0,8)+"…)"):(mode==="reset"?"Reset password":"Not signed in"))+"</b></span>";
  w.appendChild(st);
  var note=document.createElement("div");note.style.cssText="font-size:12px;color:var(--mut);margin:8px 0;line-height:1.5";
  if(signed){
    note.textContent="Projects auto-sync to your cloud account and survive refresh. Your full account page has stats, sync, and sign-out.";
    w.appendChild(note);
    openModal({title:"Profile & Cloud",body:w,actions:[{label:"Close"},{label:"Disconnect",kind:"btn-ghost",onClick:function(){try{if(Cloud.signOut)Cloud.signOut()}catch(e){}closeModal()}},{label:"Open profile page",kind:"btn-primary",icon:"user",onClick:function(){showAppPage("profile")}}]});
    return;
  }
  if(mode==="reset"){
    note.textContent="Enter your account email below — if you already typed it on the sign-in step, it carries over. Tap Send reset link, then use the email to choose a new password.";
    w.appendChild(note);
    var em2=textInput((presetEmail!=null&&String(presetEmail)!="")?presetEmail:((typeof Cloud!=="undefined"&&Cloud&&Cloud.getEmail)?Cloud.getEmail():""),"you@example.com","email");
    w.appendChild(field("Email",em2));
    openModal({title:"Reset password",body:w,actions:[{label:"Back",keep:true,onClick:function(){openProfileModal("signin",em2.value)}},{label:"Close"},{label:"Send reset link",kind:"btn-primary",icon:"send",keep:true,onClick:function(){try{var r=Cloud.sendReset(em2.value);if(r&&r.then)r.then(function(ok){if(ok)closeModal()})}catch(e){}}}]});
    return;
  }
  note.textContent="One account per email — if it's new, we create it on the spot. Sign in to auto-save projects to the cloud; without it, a refresh (or Canvas) wipes everything in this browser.";
  w.appendChild(note);
  var em=textInput((presetEmail!=null&&String(presetEmail)!="")?presetEmail:((typeof Cloud!=="undefined"&&Cloud&&Cloud.getEmail)?Cloud.getEmail():""),"you@example.com","email");
  w.appendChild(field("Email",em));
  var pw=textInput("","6+ characters","password");
  w.appendChild(field("Password",pw));
  var frow=document.createElement("div");frow.style.cssText="display:flex;justify-content:flex-end;margin:2px 0 4px";
  var fg=document.createElement("button");fg.type="button";fg.textContent="Forgot password?";fg.style.cssText="background:none;border:none;color:#818cf8;font-size:12px;font-weight:700;cursor:pointer;padding:2px 0";
  fg.onclick=function(){openProfileModal("reset",em.value)};
  frow.appendChild(fg);w.appendChild(frow);
  openModal({title:"Profile & Cloud",body:w,actions:[{label:"Close"},{label:"Sync now",kind:"btn-ghost",icon:"regen",keep:true,onClick:function(){Cloud.syncNow()}},{label:"Sign in / Sign up",kind:"btn-primary",icon:"send",keep:true,onClick:function(){try{var r=Cloud.signIn(em.value,pw.value);if(r&&r.then)r.then(function(ok){if(ok)closeModal()})}catch(e){}}}]});
}
function renderProfilePage(){
  var host=document.getElementById("profBodyEl");if(!host)return;
  var bb=document.getElementById("profBackBtn");if(bb&&!bb.dataset.wired){bb.dataset.wired="1";bb.onclick=function(){showAppPage("home")}}
  var signed=!!(typeof Cloud!=="undefined"&&Cloud&&Cloud.getUid&&Cloud.getUid());
  var email=signed?Cloud.getEmail():"";
  var sub=document.getElementById("profSubEl");if(sub)sub.textContent=signed?email:"Sign in to sync projects to the cloud.";
  var av=document.getElementById("profAvatarWrap");
  if(av){av.innerHTML="";if(signed&&email){var t=document.createElement("span");t.style.cssText="font-weight:800;font-size:20px";t.textContent=email.slice(0,1).toUpperCase();av.appendChild(t)}else{av.innerHTML=icon("user",20)}}
  host.innerHTML="";
  var st=document.createElement("div");st.className="apiBadge "+(signed?"ok":"bad");
  st.innerHTML='<span class="dot"></span><span><b>'+esc(signed?"Signed in — auto-sync on":"Not signed in")+"</b></span>";
  host.appendChild(st);
  if(!signed){
    var note=document.createElement("div");note.style.cssText="font-size:12px;color:var(--mut);margin:8px 0;line-height:1.5";
    note.textContent="One account per email — if it's new, we create it on the spot. Without sign-in, a refresh (or Canvas) wipes everything in this browser.";
    host.appendChild(note);
    var em=textInput((typeof Cloud!=="undefined"&&Cloud&&Cloud.getEmail)?Cloud.getEmail():"","you@example.com","email");
    host.appendChild(field("Email",em));
    var pw=textInput("","6+ characters","password");
    host.appendChild(field("Password",pw));
    var frow=document.createElement("div");frow.style.cssText="display:flex;justify-content:flex-end;margin:2px 0 4px";
    var fg=document.createElement("button");fg.type="button";fg.textContent="Forgot password?";fg.style.cssText="background:none;border:none;color:#818cf8;font-size:12px;font-weight:700;cursor:pointer;padding:2px 0";
    fg.onclick=function(){openProfileModal("reset",em.value)};
    frow.appendChild(fg);host.appendChild(frow);
    var row=document.createElement("div");row.style.cssText="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px";
    var go=document.createElement("button");go.type="button";go.className="btn btn-primary btn-sm";go.innerHTML=icon("send",14)+"Sign in / Sign up";
    go.onclick=function(){try{var r=Cloud.signIn(em.value,pw.value);if(r&&r.then)r.then(function(ok){if(ok)renderProfilePage()})}catch(e){}};
    row.appendChild(go);host.appendChild(row);
    return;
  }
  var uid=Cloud.getUid();
  var all=(typeof DB!=="undefined"&&DB&&DB.projects)?DB.projects:[];
  var live=all.filter(function(p){return!p.trashed});
  var mediaN=0;live.forEach(function(p){mediaN+=((p&&p.media)||[]).length});
  var grid=document.createElement("div");grid.style.cssText="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;margin:10px 0";
  [["Account",email||"(no email stored)"],["Cloud uid",uid],["Projects",String(live.length)],["Media files",String(mediaN)],["Local storage","…"]].forEach(function(s){
    var c=document.createElement("div");c.style.cssText="border:1px solid var(--line);border-radius:10px;padding:8px 10px;min-width:0";
    var k=document.createElement("div");k.style.cssText="font-size:10px;font-weight:800;color:var(--mut);text-transform:uppercase;letter-spacing:.05em";k.textContent=s[0];
    var v=document.createElement("div");v.style.cssText="font-size:13px;font-weight:700;margin-top:2px;word-break:break-all";v.textContent=s[1];
    c.appendChild(k);c.appendChild(v);grid.appendChild(c);
    if(s[0]==="Local storage"&&navigator&&navigator.storage&&navigator.storage.estimate){
      navigator.storage.estimate().then(function(e){try{var u=e.usage||0;v.textContent=(u<104857600)?Math.round(u/1048576)+" MB":(u/1073741824).toFixed(2)+" GB"}catch(err){v.textContent="n/a"}});
    }
  });
  host.appendChild(grid);
  var note2=document.createElement("div");note2.style.cssText="font-size:12px;color:var(--mut);margin:2px 0 4px;line-height:1.5";
  note2.textContent="Projects auto-sync to your cloud account and survive refresh. Use the reset option below to change your password via email.";
  host.appendChild(note2);
  var row2=document.createElement("div");row2.style.cssText="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;align-items:center";
  var sy=document.createElement("button");sy.type="button";sy.className="btn btn-primary btn-sm";sy.innerHTML=icon("regen",14)+"Sync now";sy.onclick=function(){Cloud.syncNow()};
  var rs=document.createElement("button");rs.type="button";rs.className="btn btn-ghost btn-sm";rs.innerHTML=icon("send",14)+"Email me a password-reset link";rs.onclick=function(){Cloud.sendReset(email)};
  var out=document.createElement("button");out.type="button";out.className="btn btn-ghost btn-sm";out.textContent="Sign out";
  out.onclick=function(){askConfirm("Sign out?","Cloud data stays in your Firebase project. This browser keeps working local-first.","Sign out").then(function(yes){if(!yes)return;try{var r=Cloud.signOut();if(r&&r.then)r.then(function(){renderProfilePage()});else renderProfilePage()}catch(e){}})};
  row2.appendChild(sy);row2.appendChild(rs);row2.appendChild(out);host.appendChild(row2);
}
function maybeSignInNudge(aiMsg){
  try{
    if(!aiMsg||aiMsg.error)return;
    if(!(aiMsg.tools&&aiMsg.tools.length))return;
    if(typeof Cloud!=="undefined"&&Cloud&&Cloud.getUid&&Cloud.getUid())return;
    aiMsg.text=(aiMsg.text||"")+"\n\n> **Not signed in — this project could be lost on refresh.** Tap the profile icon (top-right of Home) and sign in with your email to auto-save everything to the cloud.";
  }catch(e){}
}
var _hpb=document.getElementById("hmProfileBtn");if(_hpb&&!_hpb.dataset.wired){_hpb.dataset.wired="1";_hpb.onclick=function(){openProfile()}}
function attachJobStream(p,aiMsg){
  if(!p||!aiMsg||!aiMsg.jobId)return;
  if(activeStreams[aiMsg.jobId])return;
  var jobId=aiMsg.jobId;
  activeJobId=jobId;
  setSendBtnState(true);

  var saveTimer=0;
  var schedSave=function(){
    if(saveTimer)return;
    saveTimer=setTimeout(function(){saveTimer=0;p.updated=now();save()},350);
  };
  var tickTimer=setInterval(function(){
    if(aiMsg.done){clearInterval(tickTimer);return}
    var ts=messagesEl.querySelector('[data-think-sec="'+aiMsg.id+'"]');
    if(ts)ts.textContent=Math.max(0.1,(now()-(aiMsg.startedAt||aiMsg.t||now()))/1000).toFixed(1)+"s";
  },200);

  var cleanup=function(){
    clearInterval(tickTimer);
    if(saveTimer){clearTimeout(saveTimer);saveTimer=0}
    if(activeStreams[jobId]&&activeStreams[jobId].es){try{activeStreams[jobId].es.close()}catch(e){}}
    delete activeStreams[jobId];
    if(activeJobId===jobId){activeJobId=null;setSendBtnState(false)}
  };

  var handleArtifact=function(art){
    if(!art||!art.id)return;
    if(!Array.isArray(aiMsg.artifacts))aiMsg.artifacts=[];
    if(!aiMsg.artifacts.some(function(a){return a.id===art.id}))aiMsg.artifacts.push(art);
    if(!Array.isArray(aiMsg.appliedArtifactIds))aiMsg.appliedArtifactIds=[];
    var alreadyApplied=aiMsg.appliedArtifactIds.indexOf(art.id)>=0;
    if(!alreadyApplied){
      aiMsg.appliedArtifactIds.push(art.id);
      ensureArtifactInProject(p,art,!!art.addToTimeline).then(function(){
        if(activeId===p.id)updateStreamUI(p,aiMsg);
      });
    }
  };

  if(String(jobId).indexOf("local_")===0){
    activeStreams[jobId]={es:null,tickTimer:tickTimer};
    CANVAS_RT.runLocalChatJob(p,aiMsg,{cleanup:cleanup,schedSave:schedSave,handleArtifact:handleArtifact});
    return;
  }

  var es=new EventSource("/api/gemini/jobs/"+encodeURIComponent(jobId)+"/stream");
  activeStreams[jobId]={es:es,tickTimer:tickTimer};

  es.onmessage=function(ev){
    var payload=null;
    try{payload=JSON.parse(ev.data)}catch(e){return}
    if(!payload||!payload.type)return;

    if(payload.type==="snapshot"&&payload.snapshot){
      var sn=payload.snapshot;
      aiMsg.startedAt=sn.startedAt||aiMsg.startedAt||now();
      aiMsg.thoughtText=sn.thoughtText||"";
      aiMsg.text=sn.text||"";
      aiMsg.tools=Array.isArray(sn.tools)?sn.tools:[];
      aiMsg.sources=Array.isArray(sn.sources)?sn.sources:[];
      aiMsg.pendingConfirm=sn.pendingConfirm||null;
      aiMsg.pendingPrompt=sn.pendingPrompt||null;
      (sn.voiceProfiles||[]).forEach(function(vp){applyAiVoiceProfile(aiMsg,vp)});
      (sn.timelineOps||[]).forEach(function(b){applyAiTimelineOps(p,aiMsg,b)});
      (sn.artifacts||[]).forEach(handleArtifact);
      if(sn.status==="done"||sn.status==="cancelled"){
        aiMsg.seconds=sn.elapsedSec||Math.max(0.1,(now()-aiMsg.startedAt)/1000);
        aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
        maybeSignInNudge(aiMsg);
        aiMsg.done=true;aiMsg.error=false;
        cleanup();p.updated=now();save();
        if(activeId===p.id){renderMessages();renderEditor()}
        return;
      }
      if(sn.status==="error"){
        aiMsg.text=sn.error||"Gemini request failed.";
        aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
        aiMsg.error=true;aiMsg.done=true;
        cleanup();p.updated=now();save();
        if(activeId===p.id)renderMessages();
        toast(aiMsg.text);
        return;
      }
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="thought"&&payload.text){
      aiMsg.thoughtText=(aiMsg.thoughtText||"")+payload.text;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="chunk"&&payload.text){
      aiMsg.text=(aiMsg.text||"")+payload.text;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="tool"&&payload.tool){
      if(!Array.isArray(aiMsg.tools))aiMsg.tools=[];
      var idx=-1;
      for(var ti=0;ti<aiMsg.tools.length;ti++)if(aiMsg.tools[ti].id===payload.tool.id){idx=ti;break}
      if(idx>=0)aiMsg.tools[idx]=payload.tool;else aiMsg.tools.push(payload.tool);
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="confirm_required"&&payload.confirm){
      aiMsg.pendingConfirm=payload.confirm;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="confirm_resolved"){
      aiMsg.pendingConfirm=null;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="prompt_required"&&payload.prompt){
      aiMsg.pendingPrompt=payload.prompt;
      if(activeId===p.id){updateStreamUI(p,aiMsg);messagesEl.scrollTop=messagesEl.scrollHeight}
      schedSave();
    }else if(payload.type==="prompt_resolved"){
      aiMsg.pendingPrompt=null;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="artifact"&&payload.artifact){
      handleArtifact(payload.artifact);
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="timeline_ops"&&payload.batch){
      applyAiTimelineOps(p,aiMsg,payload.batch);
      schedSave();
    }else if(payload.type==="voice_profile"&&payload.profile){
      applyAiVoiceProfile(aiMsg,payload.profile);
      schedSave();
    }else if(payload.type==="sources"){
      if(Array.isArray(payload.sources))aiMsg.sources=payload.sources;
      if(activeId===p.id)updateStreamUI(p,aiMsg);
      schedSave();
    }else if(payload.type==="done"){
      aiMsg.seconds=payload.elapsedSec||Math.max(0.1,(now()-(aiMsg.startedAt||now()))/1000);
      if(Array.isArray(payload.sources))aiMsg.sources=payload.sources;
      aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
      maybeSignInNudge(aiMsg);
      aiMsg.done=true;aiMsg.error=false;
      cleanup();p.updated=now();save();
      if(activeId===p.id){renderMessages();renderEditor()}
    }else if(payload.type==="error"){
      aiMsg.text=payload.error||"Gemini request failed.";
      aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
      aiMsg.error=true;aiMsg.done=true;
      cleanup();p.updated=now();save();
      if(activeId===p.id)renderMessages();
      toast(aiMsg.text);
    }
  };

  es.onerror=function(){
    // Check whether the job still exists on the server; EventSource auto-reconnects if transient
    fetch("/api/gemini/jobs/"+encodeURIComponent(jobId)).then(function(r){
      if(r.status===404){
        aiMsg.done=true;aiMsg.pendingConfirm=null;aiMsg.pendingPrompt=null;
        if(!aiMsg.text){aiMsg.text="Background session expired before finishing.";aiMsg.error=true}
        cleanup();p.updated=now();save();
        if(activeId===p.id)renderMessages();
      }
    }).catch(function(){});
  };
}
function resumePendingJobs(p){
  if(!p||!Array.isArray(p.messages))return;
  var changed=false;
  for(var i=p.messages.length-1;i>=0;i--){
    var m=p.messages[i];
    if(m.role==="ai"&&!m.done){
      if(m.jobId){
        attachJobStream(p,m);
        break;
      }else if(!sending){
        m.done=true;m.error=true;
        m.text="Upload was interrupted before the server job started. Click Regenerate to retry.";
        changed=true;
      }
    }
  }
  if(changed){save();renderMessages()}
}
function copyFallbackModal(s){
  try{
    var w=document.createElement("div");
    var ta=document.createElement("textarea");ta.className="inp";ta.rows=6;ta.readOnly=true;ta.value=s;ta.style.width="100%";
    w.appendChild(ta);
    openModal({title:"Copy manually",wide:true,body:w,actions:[{label:"Select all",kind:"btn-primary",icon:"copy",keep:true,onClick:function(){try{ta.focus();ta.select();ta.setSelectionRange(0,ta.value.length)}catch(e){}}},{label:"Done"}]});
    setTimeout(function(){try{ta.focus();ta.select()}catch(e){}},50);
  }catch(e){toast("Copy blocked by browser")}
}
function legacyCopyExec(s){
  try{
    var ta=document.createElement("textarea");
    ta.value=s;ta.setAttribute("readonly","");ta.style.cssText="position:fixed;top:0;left:0;width:2em;height:2em;padding:0;border:none;outline:none;background:transparent;opacity:0.01;z-index:999999";
    document.body.appendChild(ta);ta.focus();ta.select();
    try{ta.setSelectionRange(0,ta.value.length)}catch(e){}
    var ok=false;try{ok=document.execCommand("copy")}catch(e){ok=false}
    try{document.body.removeChild(ta)}catch(e){}
    return!!ok;
  }catch(e){return false}
}
// Robust copy for hostile iframes (Gemini Canvas blocks navigator.clipboard):
// async API first, execCommand fallback, manual-select modal as last resort. Resolves true/false.
function copyText(s){
  s=String(s==null?"":s);
  if(!s){toast("Nothing to copy");return Promise.resolve(false)}
  var okMsg=function(ok){toast(ok?"Copied":"Copy blocked — select the text and press Ctrl+C");return!!ok};
  var tryLegacy=function(){var ok=legacyCopyExec(s);if(!ok)copyFallbackModal(s);return Promise.resolve(okMsg(ok))};
  try{
    if(navigator.clipboard&&typeof navigator.clipboard.writeText==="function"){
      return navigator.clipboard.writeText(s).then(function(){return okMsg(true)}).catch(function(){return tryLegacy()});
    }
  }catch(e){}
  return tryLegacy();
}
document.getElementById("sendBtn").onclick=function(){
  if(sending&&activeJobId){AI.cancelJob(activeJobId);toast("Stopping stream…");return}
  sendChat();
};
chatInputEl.addEventListener("input",function(){this.style.height="auto";this.style.height=Math.min(150,this.scrollHeight)+"px"});
chatInputEl.addEventListener("keydown",function(e){if(e.key==="Enter"&&(e.ctrlKey||e.metaKey))sendChat();else if(e.key==="Escape"&&pendingAiTool){e.preventDefault();clearPendingAiTool(false)}});
async function sendChat(){
  var p=active();if(!p||sending)return;
  var txt=chatInputEl.value.trim();
  var aiTool=pendingAiTool;
  if(aiTool&&!txt){toast("Describe what you want "+aiTool.label+" to do first");try{chatInputEl.focus()}catch(e){}return}
  if(!txt&&!staging.length){toast("Type or stage media");return}
  setSendBtnState(true);
  var jobPrompt=txt;
  if(aiTool){
    jobPrompt="[Selected editor tool: "+aiTool.label+" ("+aiTool.tool+")] "+aiTool.what+"\n\nUser's description for "+aiTool.label+": "+txt;
    clearPendingAiTool(false);
  }
  var media=staging.map(function(m){return m});staging=[];chatInputEl.value="";chatInputEl.style.height="auto";renderStaging();
  media.forEach(function(m){if(mediaSrc(m)||m.url||m.thumbUrl)p.media.unshift({id:m.id||uid(),kind:m.kind,name:m.name,size:m.size,mime:m.mime,thumbUrl:m.thumbUrl||"",dur:m.dur,dataUrl:(m.dataUrl&&m.dataUrl.indexOf("blob:")!==0)?m.dataUrl:undefined,url:m.url,textPreview:m.textPreview})});
  var userMsgId=uid();p.messages.push({id:userMsgId,role:"user",text:txt,media:media,t:now(),done:true,aiTool:aiTool?aiTool.label:undefined});
  var ai={id:uid(),role:"ai",text:"",thoughtText:"",tools:[],artifacts:[],sources:[],pendingConfirm:null,t:now(),startedAt:now(),done:false,jobId:null,appliedOpIds:[],appliedArtifactIds:[],appliedVoiceIds:[]};
  p.messages.push(ai);p.updated=now();save();renderMessages();
  try{
    var started=await AI.startChatJob({
      messageId:ai.id,
      userMessageId:userMsgId,
      prompt:jobPrompt,
      media:media,
      webSearch:!!p.web
    });
    ai.jobId=started.jobId;
    p.updated=now();save();
    attachJobStream(p,ai);
  }catch(e){
    var msg=(e&&e.message)?e.message:"Gemini request failed.";
    ai.text=msg;ai.error=true;ai.done=true;
    p.updated=now();save();renderMessages();
    setSendBtnState(false);
    toast(msg);
  }
}
async function regenerate(){
  var p=active();if(!p||sending)return;
  var lu=null;for(var i=p.messages.length-1;i>=0;i--)if(p.messages[i].role==="user"){lu=p.messages[i];break}
  var ai=null;for(var j=p.messages.length-1;j>=0;j--)if(p.messages[j].role==="ai"){ai=p.messages[j];break}
  if(!lu||!ai)return;
  setSendBtnState(true);
  ai.done=false;ai.error=false;ai.text="";ai.thoughtText="";ai.tools=[];ai.artifacts=[];ai.sources=[];ai.pendingConfirm=null;ai.jobId=null;ai.startedAt=now();ai.t=now();ai.appliedOpIds=[];ai.appliedArtifactIds=[];ai.appliedVoiceIds=[];
  p.updated=now();save();renderMessages();
  try{
    var started=await AI.startChatJob({
      messageId:ai.id,
      prompt:lu.text,
      media:lu.media||[],
      webSearch:!!p.web
    });
    ai.jobId=started.jobId;
    p.updated=now();save();
    attachJobStream(p,ai);
  }catch(e){
    var msg=(e&&e.message)?e.message:"Gemini request failed.";
    ai.text=msg;ai.error=true;ai.done=true;
    p.updated=now();save();renderMessages();
    setSendBtnState(false);
    toast(msg);
  }
}
/* editor (CapCut-style timeline + bottom toolbars + sub-tool overlay) */
var edPxSec=48;
var edPlay={playing:false,t:0,raf:0,lastTs:0};
var edElMap={};
var edActiveTool=null;
var edActiveSub=null;
var edActiveLane="V1";
/* Press-and-hold original preview: while a color panel (Adjust/Filters/Effects) is open, holding on the stage shows the original (unadjusted/unfiltered) frame; releasing restores the edited version. */
var edHoldOriginal=false;
function edHoldActivePanel(){return edActiveSub==="adjust_all"||edActiveSub==="fx_presets"||edActiveSub==="filter_presets"}
function paintHoldHint(){
  var h=document.getElementById("edHoldHint");if(!h)return;
  var show=edHoldActivePanel()||edHoldOriginal;
  h.classList.toggle("hidden",!show);
  h.classList.toggle("holding",!!edHoldOriginal);
  var t=document.getElementById("edHoldHintTextEl");
  if(t)t.textContent=edHoldOriginal?"Original version":"Press and hold to see original version";
}
function edHoldStart(e){
  if(edHoldOriginal||!edHoldActivePanel())return;
  if(e&&e.target&&e.target.closest&&e.target.closest("button"))return;
  edHoldOriginal=true;paintHoldHint();
  try{paintStage()}catch(err){}
}
function edHoldEnd(){
  if(!edHoldOriginal)return;
  edHoldOriginal=false;paintHoldHint();
  try{paintStage()}catch(err){}
}
try{
  var edHoldWrapEl=document.getElementById("edStageWrap");
  if(edHoldWrapEl){
    edHoldWrapEl.addEventListener("pointerdown",function(e){edHoldStart(e)});
    window.addEventListener("pointerup",edHoldEnd);
    window.addEventListener("pointercancel",edHoldEnd);
    window.addEventListener("blur",edHoldEnd);
  }
}catch(eHoldBind){}
var edUploadTargetTrack="V1";
var ED_ASPECTS={"16:9":{w:16,h:9,rw:1280,rh:720,label:"16:9 Wide"},"9:16":{w:9,h:16,rw:720,rh:1280,label:"9:16 Vertical"},"1:1":{w:1,h:1,rw:1080,rh:1080,label:"1:1 Square"},"4:5":{w:4,h:5,rw:864,rh:1080,label:"4:5 Portrait"}};
function edVideoTracks(){
  var E=ed();
  if(!Array.isArray(E.videoTracks)||!E.videoTracks.length)E.videoTracks=["V1"];
  if(E.videoTracks.indexOf("V1")<0)E.videoTracks.unshift("V1");
  (E.clips||[]).forEach(function(c){
    if(c&&(c.kind==="video"||c.kind==="image")&&/^V\d+$/.test(c.track||"")&&E.videoTracks.indexOf(c.track)<0)E.videoTracks.push(c.track);
  });
  return E.videoTracks;
}
function edNextVideoTrackId(){
  var vt=edVideoTracks(),n=2;
  while(vt.indexOf("V"+n)>=0)n++;
  return "V"+n;
}
function edAddVideoTrack(){
  var E=ed(),vt=edVideoTracks();
  var nid=edNextVideoTrackId();
  vt.push(nid);E.videoTracks=vt;
  edActiveLane=nid;edUploadTargetTrack=nid;
  if(active())active().updated=now();
  save();renderTimeline();renderBottomBar();
  toast("Created Video "+nid.slice(1)+" layer");
  return nid;
}
var TIMELINE_PAD_L=30;
function tToX(t){return TIMELINE_PAD_L+Math.max(0,+t||0)*edPxSec}
function xToT(x){return Math.max(0,(x-TIMELINE_PAD_L)/edPxSec)}
var edPinX=135;
function edPinOffset(){var pad=45,rw=60;try{var inner=document.getElementById("edTlInner");if(inner){var cs=getComputedStyle(inner);var pf=parseFloat(cs.paddingLeft);if(isFinite(pf))pad=pf}var rail=document.getElementById("edTrackRail");if(rail&&rail.offsetWidth)rw=rail.offsetWidth}catch(e){}return pad+rw+TIMELINE_PAD_L}
function edLayoutPlayhead(){try{edPinX=edPinOffset();var ph=document.getElementById("edPlayheadEl");if(ph)ph.style.left=edPinX+"px"}catch(e){}}
function edLaneMetaMap(){var E=ed();if(!E.laneMeta||typeof E.laneMeta!=="object")E.laneMeta={};return E.laneMeta}
function edLaneMeta(lid){var m=edLaneMetaMap();return m[lid]||{}}
function edSetLaneMeta(lid,patch){var m=edLaneMetaMap();m[lid]=Object.assign({},m[lid]||{},patch);if(active())active().updated=now();save()}
function isLaneLocked(lid){return !!edLaneMeta(lid).locked}
function isLaneHidden(lid){return !!edLaneMeta(lid).hidden}
function isLaneMuted(lid){return !!edLaneMeta(lid).muted}
function edLaneAcceptsPlus(lid){return !!lid&&lid!=="FX"&&lid!=="ADJ"}
function syncQuickAddBtn(){
  var qb=document.getElementById("edQuickAddBtn");
  if(!qb)return;
  qb.classList.remove("hidden");
  var lid=edLaneAcceptsPlus(edActiveLane)?edActiveLane:"V1";
  var lblMap={OV:"Add overlay",A1:"Add audio / voice",T1:"Add text"};
  qb.title=lblMap[lid]||("Add media to "+lid);
}
function syncCoverAddBtn(){var b=document.getElementById("edCoverAddBtn");if(!b)return;var has=false;try{edLayers().forEach(function(c){if(c.kind==="video"||c.kind==="image"||c.kind==="overlay")has=true})}catch(e){}b.classList.toggle("hidden",has);var h=document.getElementById("edStageHint");if(h)h.style.opacity=has?"1":"0"}
function triggerAddForLane(lid){
  if(!edLaneAcceptsPlus(lid))return;
  if(isLaneLocked(lid)){toast("Unlock this layer first");return}
  if(lid==="OV"){edUploadTargetTrack="overlay";openToolSub("overlay","media");return}
  if(lid==="A1"){openToolSub("audio","voiceover");return}
  if(lid==="T1"){edQuickAddText();return}
  edUploadTargetTrack=/^V\d+$/.test(lid)?lid:"V1";
  openToolSub("edit","media");
}
function edLanes(){
  var vt=edVideoTracks();
  var nm=function(id,def){var l=edLaneMeta(id).label;return(l&&String(l).trim())?String(l).trim():def};
  var list=[
    {id:"V1",cls:"lane-V1",label:nm("V1","Cover"),icon:"film",isVideo:true,match:function(c){return(c.kind==="video"||c.kind==="image")&&(c.track||"V1")==="V1"}},
    {id:"OV",cls:"lane-OV",label:nm("OV","Overlay"),icon:"layers",isOverlay:true,match:function(c){return c.kind==="overlay"||((c.kind==="video"||c.kind==="image")&&c.track==="overlay")}}
  ];
  vt.forEach(function(tid){
    if(tid==="V1")return;
    list.push({id:tid,cls:"lane-VN",label:nm(tid,"Video "+tid.slice(1)),icon:"film",isVideo:true,isExtraVideo:true,match:function(c){return(c.kind==="video"||c.kind==="image")&&c.track===tid}});
  });
  list.push(
    {id:"A1",cls:"lane-A1",label:nm("A1","Audio"),icon:"music",isAudio:true,match:function(c){return c.kind==="audio"}},
    {id:"T1",cls:"lane-T1",label:nm("T1","Text"),icon:"type",match:function(c){return c.kind==="text"}},
    {id:"FX",cls:"lane-FX",label:nm("FX","Effects"),icon:"spark",match:function(c){return c.kind==="effect"}},
    {id:"ADJ",cls:"lane-ADJ",label:nm("ADJ","Filter"),icon:"rings",match:function(c){return c.kind==="filter"}}
  );
  return list;
}
function laneIdForClip(c){
  if(!c)return"V1";
  if(c.kind==="overlay"||c.track==="overlay")return"OV";
  if(c.kind==="video"||c.kind==="image")return /^V\d+$/.test(c.track||"")?c.track:"V1";
  if(c.kind==="audio")return"A1";
  if(c.kind==="text")return"T1";
  if(c.kind==="effect")return"FX";
  if(c.kind==="filter")return"ADJ";
  return"V1";
}
function edTrackRank(c){
  if(!c)return 0;
  if(c.kind==="overlay"||c.track==="overlay")return 1000;
  if(c.kind==="video"||c.kind==="image"){
    var m=String(c.track||"V1").match(/^V(\d+)$/);
    return m?(+m[1]*10):10;
  }
  if(c.kind==="text")return 2000;
  if(c.kind==="audio")return 3000;
  return 500;
}
function edVisualLayersSorted(){
  return edLayers().map(function(c,idx){return{c:c,idx:idx,r:edTrackRank(c)}}).filter(function(o){return o.c.kind!=="effect"&&o.c.kind!=="filter"}).sort(function(a,b){return a.r!==b.r?(a.r-b.r):(a.idx-b.idx)}).map(function(o){return o.c});
}
function edSetActiveLane(lid,syncTool){
  edActiveLane=lid||"V1";
  if(edActiveLane==="OV")edUploadTargetTrack="overlay";
  else if(/^V\d+$/.test(edActiveLane))edUploadTargetTrack=edActiveLane;
  var cells=document.querySelectorAll("#edTrackRail .edRailCell");
  for(var i=0;i<cells.length;i++){
    var on=cells[i].dataset.laneId===edActiveLane;
    cells[i].classList.toggle("expanded",on);
    cells[i].classList.toggle("active",on);
  }
  var lanes=document.querySelectorAll("#edLanes .edLane");
  for(var j=0;j<lanes.length;j++){
    var lEl=lanes[j],isOn=lEl.dataset.laneId===edActiveLane;
    lEl.classList.toggle("expanded",isOn);
    var oldP=lEl.querySelector(".edTrackPlus");
    if(oldP&&!isOn)oldP.remove();
    if(isOn&&!oldP&&edLaneAcceptsPlus(edActiveLane)){
      var maxEnd=0;
      edLayers().forEach(function(c){if(laneIdForClip(c)===edActiveLane){var e2=(+c.start||0)+(+c.dur||0);if(e2>maxEnd)maxEnd=e2}});
      var pb=document.createElement("button");pb.className="edTrackPlus";
      pb.title="Add to "+edActiveLane;
      pb.style.left=Math.max(tToX(0),tToX(maxEnd)+10)+"px";
      pb.innerHTML=icon("plus",15);
      pb.onclick=function(ev){ev.stopPropagation();triggerAddForLane(edActiveLane)};
      lEl.appendChild(pb);
    }
  }
  syncQuickAddBtn();
  if(syncTool){
    var map={OV:"overlay",A1:"audio",T1:"text",FX:"effects",ADJ:"filters"};
    edActiveTool=map[edActiveLane]||"edit";
    renderBottomBar();
  }
}
var ED_FX={none:"",pop:"saturate(1.45) contrast(1.12)",noir:"grayscale(1) contrast(1.18)",warm:"sepia(.5) saturate(1.35) contrast(1.05)",cool:"hue-rotate(-20deg) saturate(1.3)",glow:"brightness(1.18) saturate(1.6)",fade:"brightness(1.12) saturate(.7)",blur:"blur(4px)",cinematic:"contrast(1.12) saturate(1.08) brightness(.97)",bw:"grayscale(1) contrast(1.18)",vivid:"saturate(1.8) contrast(1.15)",vintage:"sepia(.45) saturate(.85) contrast(1.05)",glitch:"contrast(1.25) saturate(1.4) hue-rotate(18deg)",camfocus:"blur(1.6px) brightness(1.06) saturate(1.05)",videocam:"saturate(1.45) contrast(1.28) brightness(1.04)",oldtv:"sepia(.3) saturate(.55) contrast(1.22)",kinetic:"saturate(1.35) contrast(1.22)",highlight:"brightness(1.16) contrast(1.1)",rollfilm:"sepia(.25) saturate(.8) contrast(1.12)",leak:"sepia(.55) hue-rotate(-14deg) saturate(1.55) brightness(1.08)",grim:"grayscale(.7) contrast(1.32) brightness(.86)",sharpen:"contrast(1.18) saturate(1.12)",grain:"sepia(.2) contrast(1.28) brightness(.94)",chromatic:"hue-rotate(20deg) saturate(1.45)",dream:"blur(3px) brightness(1.12) saturate(1.1)",minizoom:"saturate(1.08)",beatzoom:"saturate(1.2) contrast(1.1)",tunnelzoom:"",slamzoom:"contrast(1.08)",zoomlens:"",slowzooms:"brightness(1.04)",camerashake:"",shake:"",flashshake:"",motionbg:"",onoff:"",wobblyflash:"",partyflash:"",disco:"saturate(1.3)"};
var ED_FX_ANIM={minizoom:1,zoomlens:1,slowzooms:1,beatzoom:1,tunnelzoom:1,slamzoom:1,camerashake:1,shake:1,flashshake:1,motionbg:1,onoff:1,wobblyflash:1,partyflash:1,disco:1,oldtv:1,glitch:1};
function scaleFxFilter(str,k){
  if(!str||k==null||Math.abs(k-1)<0.001)return str||"";
  return str.replace(/(brightness|contrast|saturate|blur|hue-rotate|sepia|grayscale|invert)\(([-0-9.]+)([a-z%]*)/g,function(m,fn,num,unit){
    var v=parseFloat(num);if(isNaN(v))return m;
    var nv=(fn==="brightness"||fn==="contrast"||fn==="saturate")?(1+(v-1)*k):(v*k);
    return fn+"("+(Math.round(nv*1000)/1000)+unit;
  });
}
function fxAnimAt(c,t,W){
  var o={dx:0,dy:0,sc:1,fl:""};
  var k=c&&c.fx;if(!k||k==="none"||!ED_FX_ANIM[k])return o;
  var lt=Math.max(0,(+t||0)-(+c.start||0))*Math.max(0,(c.fxSpeed==null?1:+c.fxSpeed));
  var inten=Math.max(0,Math.min(1,(c.fxRange==null?100:+c.fxRange)/100));
  var wpx=Math.max(100,+W||640)*0.014*inten;
  var lerp1=function(v){return 1+(v-1)*inten};
  switch(k){
    case "camerashake":o.dx=(Math.sin(lt*47)+Math.sin(lt*31+1.7)*0.6)*wpx;o.dy=(Math.cos(lt*53+0.6)+Math.sin(lt*41)*0.6)*wpx*0.7;break;
    case "shake":o.dx=Math.sin(lt*39)*wpx*1.25;o.dy=Math.cos(lt*44+1.2)*wpx*0.9;break;
    case "flashshake":o.dx=Math.sin(lt*43)*wpx;o.dy=Math.cos(lt*37)*wpx*0.8;o.fl=" brightness("+lerp1((Math.floor(lt*5)%2)?1.35:0.8).toFixed(2)+")";break;
    case "motionbg":o.dx=Math.sin(lt*7)*wpx*0.7;o.dy=Math.cos(lt*5.3)*wpx*0.5;o.sc=1+0.03*inten*Math.sin(lt*3.1);break;
    case "minizoom":o.sc=1+0.06*inten*(0.5-0.5*Math.cos(lt*Math.PI*2/3));break;
    case "slowzooms":o.sc=1+0.09*inten*(0.5-0.5*Math.cos(lt*Math.PI*2/4));break;
    case "zoomlens":o.sc=1+0.13*inten*(0.5-0.5*Math.cos(lt*Math.PI*2/2.5));break;
    case "beatzoom":{var bp=(lt*2)%2,bv=Math.abs(bp-1);o.sc=1+0.11*inten*bv*bv;break}
    case "tunnelzoom":o.sc=1+0.18*inten*((lt*1.3)%1);break;
    case "slamzoom":o.sc=1+0.22*inten*Math.exp(-4*(lt%0.9));break;
    case "onoff":o.fl=" brightness("+lerp1((Math.floor(lt/0.45)%2===0)?1.18:0.68).toFixed(2)+")";break;
    case "wobblyflash":o.fl=" brightness("+(1+0.32*inten*Math.abs(Math.sin(lt*9))).toFixed(2)+")";o.sc=1+0.02*inten*Math.sin(lt*13);break;
    case "partyflash":o.fl=" brightness("+lerp1((Math.floor(lt*6)%2)?1.32:0.82).toFixed(2)+") saturate("+lerp1(1.35).toFixed(2)+")";break;
    case "disco":o.fl=" hue-rotate("+Math.round((lt*90)%360)+"deg) saturate("+(1+0.3*inten).toFixed(2)+")";break;
    case "oldtv":o.fl=" brightness("+(1+0.05*inten*Math.sin(lt*61)+0.03*inten*Math.sin(lt*17)).toFixed(3)+")";break;
    case "glitch":o.dx=(Math.sin(lt*57)>0.86)?(wpx*(0.6+inten)):0;o.fl=" hue-rotate("+Math.round(14*inten*Math.sin(lt*23))+"deg)";break;
  }
  return o;
}
var ED_FXN={pop:"Pop",noir:"Noir",warm:"Warm",cool:"Cool",glow:"Glow",fade:"Fade",blur:"Blur"};
function ed(){var p=active();if(!p)return{clips:[],aspect:"16:9",videoTracks:["V1"]};if(!p.editor)p.editor={clips:[],sel:null,aspect:"16:9",videoTracks:["V1"]};if(!p.editor.aspect||!ED_ASPECTS[p.editor.aspect])p.editor.aspect="16:9";return p.editor}
function edAspect(){return ed().aspect||"16:9"}
function normLayer(c){
  if(c.start==null||isNaN(+c.start))c.start=0;
  if(c.dur==null||!(+c.dur>0))c.dur=3;
  if(c.mediaOffset==null||isNaN(+c.mediaOffset)||+c.mediaOffset<0)c.mediaOffset=0;
  if(c.kind==="video"||c.kind==="image"){
    if(c.track!=="overlay"&&!/^V\d+$/.test(c.track||""))c.track="V1";
  }
  if(c.x==null)c.x=50;if(c.y==null)c.y=50;
  if(c.scale==null)c.scale=100;
  if(c.opacity==null)c.opacity=100;
  if(c.visible==null)c.visible=true;
  if(c.fontSize==null)c.fontSize=28;
  if(!c.color)c.color="#ffffff";
  if(c.volume==null)c.volume=100;
  if(!c.fx)c.fx="none";
  if(!c.mask)c.mask="none";
  if(!c.transition)c.transition="cut";
  if(c.brightness==null)c.brightness=100;
  if(c.contrast==null)c.contrast=100;
  if(c.saturate==null)c.saturate=100;
  if(c.blur==null)c.blur=0;
["brilliance","sharpen","clarity","graphs","highlights","shadows","whites","blacks","temp","fadeAdj","vignette","grainAdj","hslS","hslL"].forEach(function(f){if(c[f]==null||isNaN(+c[f]))c[f]=0;c[f]=Math.max(-100,Math.min(100,+c[f]))});
if(c.hslH==null||isNaN(+c.hslH))c.hslH=0;c.hslH=Math.max(-180,Math.min(180,+c.hslH));
if(c.hueAdj==null||isNaN(+c.hueAdj))c.hueAdj=0;c.hueAdj=Math.max(-180,Math.min(180,+c.hueAdj));
  if(c.rotation==null)c.rotation=0;
  if(c.fxSpeed==null||isNaN(+c.fxSpeed))c.fxSpeed=1;c.fxSpeed=Math.max(0,Math.min(2,+c.fxSpeed));
  if(c.fxRange==null||isNaN(+c.fxRange))c.fxRange=100;c.fxRange=Math.max(0,Math.min(100,+c.fxRange));
  if(c.speed==null||!(+c.speed>0))c.speed=1;
  c.speed=Math.max(0.1,Math.min(100,+c.speed||1));
  if(c.pitch==null)c.pitch=false;c.pitch=!!c.pitch;
  c.cropL=Math.max(0,Math.min(92,+c.cropL||0));c.cropT=Math.max(0,Math.min(92,+c.cropT||0));
  c.cropR=Math.max(0,Math.min(92,+c.cropR||0));c.cropB=Math.max(0,Math.min(92,+c.cropB||0));
  if(c.cropL+c.cropR>92)c.cropR=Math.max(0,92-c.cropL);
  if(c.cropT+c.cropB>92)c.cropB=Math.max(0,92-c.cropT);
  if(!c.cropAspect)c.cropAspect="custom";
  c.flipH=!!c.flipH;c.flipV=!!c.flipV;
  if(c.fadeIn==null||isNaN(+c.fadeIn))c.fadeIn=0;
  if(c.fadeOut==null||isNaN(+c.fadeOut))c.fadeOut=0;
  if(c.textBg==null)c.textBg="";
  if(!c.textAlign)c.textAlign="center";
  if(c.textShadow==null)c.textShadow=true;
  return c;
}
function edLayers(){var E=ed();if(!E.clips)E.clips=[];E.clips.forEach(normLayer);return E.clips}
function edSel(){var E=ed();for(var i=0;i<(E.clips||[]).length;i++)if(E.clips[i].id===E.sel)return normLayer(E.clips[i]);return null}
function edEnsureSel(){var c=edSel();if(c)return c;var t=edPlay.t,ls=edLayers();for(var i=ls.length-1;i>=0;i--){var x=ls[i];if(laneIdForClip(x)===edActiveLane&&t>=(+x.start||0)&&t<(+x.start||0)+(+x.dur||0)){ed().sel=x.id;save();markSel();renderTimeline();return x}}for(var j=ls.length-1;j>=0;j--){var y=ls[j];if(t>=(+y.start||0)&&t<(+y.start||0)+(+y.dur||0)){ed().sel=y.id;edActiveLane=laneIdForClip(y);save();markSel();renderTimeline();return y}}if(ls.length){ed().sel=ls[ls.length-1].id;edActiveLane=laneIdForClip(ls[ls.length-1]);save();markSel();renderTimeline();return ls[ls.length-1]}return null}
function edTotal(){var m=9;edLayers().forEach(function(c){var e=(+c.start||0)+(+c.dur||0);if(e>m)m=e});return Math.round(m*10)/10}
function edStop(){edPlay.playing=false;if(edPlay.raf){cancelAnimationFrame(edPlay.raf);edPlay.raf=0}edPlay.lastTs=0;Object.keys(edElMap).forEach(function(id){var m=edElMap[id];if(m&&m.media&&(m.media.tagName==="VIDEO"||m.media.tagName==="AUDIO")){try{m.media.pause()}catch(e){}}});paintPlayBtn()}
function paintPlayBtn(){var b=document.getElementById("edPlayBtn");if(!b)return;b.innerHTML=icon(edPlay.playing?"pause":"play",16)}
function fmtHund(t){t=Math.max(0,+t||0);var m=Math.floor(t/60),s=Math.floor(t%60),h=Math.floor((t%1)*100);return (m<10?"0"+m:""+m)+":"+(s<10?"0"+s:""+s)+"."+(h<10?"0"+h:""+h)}
function updateTimeEl(){var el=document.getElementById("edTimeEl");if(el)el.innerHTML=fmtHund(edPlay.t)+' <span class="edTimeTot">/ '+fmtHund(edTotal())+"</span>"}
var edScrubbing=false;
function edSeek(t,precise,fromScroll){t=Math.max(0,Math.min(edTotal(),+t||0));edPlay.t=precise?Math.round(t*1000)/1000:Math.round(t*100)/100;paintStage();paintPlayhead();updateTimeEl();if(!fromScroll)edFollowPlayhead()}
var edProgrammaticScroll=false,edProgScrollX=0,edLastUserScrollTs=0,edLastTlViewW=0,edTlResizeT=null;
function edFollowPlayhead(){var sc=document.getElementById("edTlScroll"),body=document.getElementById("edTlBody");if(!sc||!body)return;var max=Math.max(0,sc.scrollWidth-sc.clientWidth);var want=Math.max(0,Math.min(max,tToX(edPlay.t)-TIMELINE_PAD_L));if(Math.abs(sc.scrollLeft-want)>0.5){edProgrammaticScroll=true;edProgScrollX=want;sc.scrollLeft=want}}
function sizeStage(){
  var w=document.getElementById("edStageWrap"),s=document.getElementById("edStage");
  if(!w||!s)return;
  var asp=ED_ASPECTS[edAspect()]||ED_ASPECTS["16:9"];
  var badge=document.getElementById("edAspectBadgeEl");if(badge)badge.textContent="Preview · "+edAspect();
  var hab=document.getElementById("edHeadAspectBtn");if(hab)hab.textContent=edAspect();
  var r=w.getBoundingClientRect();var W=r.width-2,H=r.height-2;
  if(W<40||H<40){s.style.width="100%";s.style.height="100%";return}
  var h=W*asp.h/asp.w,sw;
  if(h>H){h=H;sw=H*asp.w/asp.h}else{sw=W}
  s.style.width=Math.floor(sw)+"px";s.style.height=Math.floor(h)+"px";
}
function stagePx(){var s=document.getElementById("edStage");return s&&s.clientWidth>50?s.clientWidth:640}
function renderEditor(){var p=active();if(!p)return;edStop();buildStage();renderTimeline();sizeStage();paintStage();paintPlayhead();paintPlayBtn();updateTimeEl();renderBottomBar();if(edActiveSub)renderToolOverlay()}
var edLibCache=null;
function edLibPresets(){if(edLibCache)return edLibCache;var P=[["Sunset",["#f97316","#db2777"]],["Ocean",["#0ea5e9","#6366f1"]],["Neon",["#22d3ee","#a855f7"]],["Mono",["#475569","#020617"]]];edLibCache=P.map(function(q){var cv=document.createElement("canvas");cv.width=320;cv.height=180;var x=cv.getContext("2d");var g=x.createLinearGradient(0,0,320,180);g.addColorStop(0,q[1][0]);g.addColorStop(1,q[1][1]);x.fillStyle=g;x.fillRect(0,0,320,180);x.fillStyle="rgba(255,255,255,.85)";x.font="bold 26px sans-serif";x.textAlign="center";x.fillText(q[0],160,98);return{name:q[0],dataUrl:cv.toDataURL("image/png")}});return edLibCache}
function renderTray(){if(edActiveSub)renderToolOverlay()}
function renderLayerPanel(){if(edActiveSub)renderToolOverlay()}
function renderInspector(){if(edActiveSub)renderToolOverlay()}
function teardownStageMedia(){
  Object.keys(edElMap).forEach(function(id){var m=edElMap[id];if(m&&m.media)unloadMediaEl(m.media)});
  edElMap={};
  var st=document.getElementById("edStage");
  if(st)st.innerHTML="";
}
function buildStage(){
  var st=document.getElementById("edStage");if(!st)return;
  var visLayers=edVisualLayersSorted();
  var hint=document.getElementById("edStageHint");if(hint)hint.style.display=visLayers.length?"none":"flex";
  var curIds=[];
  for(var ci=0;ci<st.children.length;ci++)curIds.push(st.children[ci].dataset.lid||"");
  var sameOrder=curIds.length===visLayers.length;
  if(sameOrder){
    for(var vi=0;vi<visLayers.length;vi++){
      var vc=visLayers[vi],vSrc=clipSrc(vc),ex=edElMap[vc.id];
      if(curIds[vi]!==vc.id||!ex||ex.kind!==vc.kind||ex.src!==vSrc){sameOrder=false;break}
    }
  }
  if(sameOrder){
    visLayers.forEach(function(c){
      var m=edElMap[c.id];if(!m)return;
      m.box.className="edLayer"+(ed().sel===c.id?" sel":"");
      if(c.kind==="text"&&m.box.firstChild&&m.box.firstChild.className==="edLayerTxt")m.box.firstChild.textContent=c.text||"";
    });
    return;
  }
  var prevMap=edElMap,nextMap={},keepIds={};
  visLayers.forEach(function(c){keepIds[c.id]=true});
  Object.keys(prevMap).forEach(function(oldId){
    var om=prevMap[oldId],stillHas=false;
    if(keepIds[oldId]){
      for(var ki=0;ki<visLayers.length;ki++){if(visLayers[ki].id===oldId&&om.kind===visLayers[ki].kind&&om.src===clipSrc(visLayers[ki])){stillHas=true;break}}
    }
    if(!stillHas){if(om&&om.media)unloadMediaEl(om.media);if(om&&om.box&&om.box.parentNode)om.box.parentNode.removeChild(om.box)}
  });
  var frag=document.createDocumentFragment();
  visLayers.forEach(function(c){
    var cSrc=clipSrc(c),ex=prevMap[c.id];
    if(ex&&ex.kind===c.kind&&ex.src===cSrc){
      ex.box.className="edLayer"+(ed().sel===c.id?" sel":"");
      if(c.kind==="text"&&ex.box.firstChild&&ex.box.firstChild.className==="edLayerTxt")ex.box.firstChild.textContent=c.text||"";
      nextMap[c.id]=ex;frag.appendChild(ex.box);return;
    }
    var d=document.createElement("div");d.className="edLayer"+(ed().sel===c.id?" sel":"");d.dataset.lid=c.id;
    var inner=null,media=null;
    var cMedia=c.mediaId?((active()&&active().media||[]).find(function(pm){return pm.id===c.mediaId})||null):null;
    var ytEmbedId=(cMedia&&cMedia.youtubeId&&(cMedia.mime==="video/youtube"||!cSrc||/(youtube\.com|youtu\.be)/i.test(cSrc)))?cMedia.youtubeId:"";
    if(ytEmbedId){
      inner=document.createElement("iframe");
      var _s0=Math.max(0,Math.floor(+c.mediaOffset||0));
      var _e0=Math.max(0,Math.floor((+c.mediaOffset||0)+(+c.dur||0)));
      inner.src="https://www.youtube.com/embed/"+encodeURIComponent(ytEmbedId)+"?start="+_s0+(_e0>_s0?("&end="+_e0):"")+"&modestbranding=1&rel=0&playsinline=1";
      inner.title="YouTube reference preview (trim via clip handles)";
      inner.allow="autoplay; encrypted-media; picture-in-picture";
      inner.allowFullscreen=true;
      try{inner.setAttribute("referrerpolicy","strict-origin-when-cross-origin")}catch(e){}
      inner.style.cssText="width:100%;height:100%;border:0;display:block;background:#000";
    }else if((c.kind==="image"||c.kind==="overlay")&&cSrc){
      inner=document.createElement("img");inner.src=cSrc;inner.draggable=false;
    }else if(c.kind==="video"&&cSrc){
      inner=document.createElement("video");inner.preload="metadata";inner.playsInline=true;inner.src=cSrc;
      inner.addEventListener("loadedmetadata",function(){
        if(!edPlay.playing&&inner._edWant!=null&&Math.abs((inner.currentTime||0)-inner._edWant)>0.05){
          inner._edLastSeekAt=performance.now();
          try{inner.currentTime=inner._edWant}catch(e){}
        }
      });
      inner.addEventListener("seeked",function(){
        if(!edPlay.playing&&inner._edWant!=null&&Math.abs((inner.currentTime||0)-inner._edWant)>0.08){
          inner._edLastSeekAt=performance.now();
          try{inner.currentTime=inner._edWant}catch(e){}
        }
      });
      inner.onerror=function(){
        if(!d.querySelector(".edLayerAud")){
          var fb=document.createElement("div");fb.className="edLayerAud";fb.style.pointerEvents="none";
          fb.innerHTML=icon("film",14)+"<span>Preview codec unsupported ("+esc((c.name||"video").slice(0,18))+")</span>";
          d.appendChild(fb);
        }
      };
      media=inner;
    }else if(c.kind==="text"){
      inner=document.createElement("div");inner.className="edLayerTxt";inner.textContent=c.text||"";
    }else{
      inner=document.createElement("div");inner.className="edLayerAud";inner.innerHTML=icon("volume",14)+"<span>"+esc((c.name||"audio").slice(0,18))+"</span>";
      if(cSrc){
        var au=document.createElement("audio");au.preload="metadata";au.src=cSrc;
        au.addEventListener("loadedmetadata",function(){
          if(!edPlay.playing&&au._edWant!=null&&Math.abs((au.currentTime||0)-au._edWant)>0.08){
            au._edLastSeekAt=performance.now();
            try{au.currentTime=au._edWant}catch(e){}
          }
        });
        au.addEventListener("seeked",function(){
          if(!edPlay.playing&&au._edWant!=null&&Math.abs((au.currentTime||0)-au._edWant)>0.1){
            au._edLastSeekAt=performance.now();
            try{au.currentTime=au._edWant}catch(e){}
          }
        });
        d.appendChild(au);media=au;
      }
    }
    d.appendChild(inner);
    var vigEl=null,grnEl=null;
    if(cropKindOk(c)){
      vigEl=document.createElement("div");vigEl.className="edVig";vigEl.style.display="none";d.appendChild(vigEl);
      grnEl=document.createElement("div");grnEl.className="edGrain";grnEl.style.display="none";d.appendChild(grnEl);
    }
    nextMap[c.id]={box:d,media:media,kind:c.kind,src:cSrc,vig:vigEl,grn:grnEl};
    d.addEventListener("pointerdown",onLayerPointer);frag.appendChild(d);
  });
  edElMap=nextMap;
  st.innerHTML="";
  st.appendChild(frag);
}
function buildClipFilter(c){
  if(typeof edHoldOriginal!=="undefined"&&edHoldOriginal)return "";
  var parts=[];
  if(c.fx&&c.fx!=="none"&&ED_FX[c.fx])parts.push(scaleFxFilter(ED_FX[c.fx],(c.fxRange==null?100:+c.fxRange)/100));
  var av=function(f){var n=+c[f]||0;return Math.max(-100,Math.min(100,n))};
  var B=c.brightness==null?100:+c.brightness,C=c.contrast==null?100:+c.contrast,S=c.saturate==null?100:+c.saturate;
  var br=av("brilliance"),sh=av("sharpen"),cl=av("clarity"),gr=av("graphs"),hi=av("highlights"),sd=av("shadows"),wh=av("whites"),bl=av("blacks"),tp=av("temp"),fd=av("fadeAdj");
  S*=1+br*0.0025+sh*0.0008+cl*0.0012+gr*0.001-fd*0.0016;
  C*=1+br*0.002+sh*0.0022+cl*0.0035+gr*0.003+hi*0.0012-sd*0.0012+wh*0.0014-bl*0.0018-fd*0.0022;
  B*=1+br*0.0012+cl*0.0006+hi*0.0016+sd*0.0018+wh*0.0024+bl*0.0012+fd*0.0016;
  var hslS=av("hslS"),hslL=av("hslL");
  S*=1+hslS*0.01;B*=1+hslL*0.0035;
  B=Math.max(0,B);C=Math.max(0,C);S=Math.max(0,S);
  if(Math.abs(B-100)>0.01)parts.push("brightness("+(B/100).toFixed(3)+")");
  if(Math.abs(C-100)>0.01)parts.push("contrast("+(C/100).toFixed(3)+")");
  if(Math.abs(S-100)>0.01)parts.push("saturate("+(S/100).toFixed(3)+")");
  if(tp>0)parts.push("sepia("+Math.min(0.65,tp*0.005).toFixed(3)+")");
  else if(tp<0){parts.push("hue-rotate("+(tp*0.25).toFixed(1)+"deg)");parts.push("saturate("+(1+Math.abs(tp)*0.0015).toFixed(3)+")")}
  var hueTot=(+c.hueAdj||0)+(+c.hslH||0);
  if(Math.abs(hueTot)>0.01)parts.push("hue-rotate("+hueTot.toFixed(1)+"deg)");
  if(c.blur&&+c.blur>0)parts.push("blur("+(+c.blur)+"px)");
  return parts.join(" ");
}
function layerFadeMul(c,t){
  var s=+c.start||0,e=s+(+c.dur||0),mul=1;
  if(c.fadeIn>0&&t-s<c.fadeIn)mul*=Math.max(0,(t-s)/c.fadeIn);
  if(c.fadeOut>0&&e-t<c.fadeOut)mul*=Math.max(0,(e-t)/c.fadeOut);
  return Math.max(0,Math.min(1,mul));
}
function paintStage(){
  var t=edPlay.t,W=stagePx(),layers=edLayers(),st=document.getElementById("edStage");
  var globalFx=[];
  layers.forEach(function(c){
    if((c.kind==="effect"||c.kind==="filter")&&c.visible!==false&&!isLaneHidden(laneIdForClip(c))&&t>=(+c.start||0)&&t<(+c.start||0)+(+c.dur||0)){
      var f=buildClipFilter(c);if(f)globalFx.push(f);
    }
  });
  if(st)st.style.filter=globalFx.join(" ");
  for(var li=0;li<layers.length;li++){(function(c){
    var m=edElMap[c.id];if(!m)return;
    var box=m.box,inner=box.firstChild;
    var lid=laneIdForClip(c);
    var laneOff=c.kind==="audio"?isLaneMuted(lid):isLaneHidden(lid);
    var on=c.visible!==false&&!laneOff&&t>=(+c.start||0)&&t<(+c.start||0)+(+c.dur||0);
    box.style.display=on?"block":"none";
    if(!on){if(m.media){try{m.media.pause()}catch(e){}}return}
    if(m.media&&m.media.preload!=="auto"){try{m.media.preload="auto"}catch(e){}}
    box.style.left=c.x+"%";
    box.style.top=c.y+"%";
    var sc=(+c.scale||100)/100;
    var sx=sc*(c.flipH?-1:1),sy=sc*(c.flipV?-1:1);
    var localT=Math.max(0,t-(+c.start||0));
    var trDur=0.45,trP=Math.min(1,localT/trDur);
    var fxA=(typeof edHoldOriginal!=="undefined"&&edHoldOriginal)?{dx:0,dy:0,sc:1,fl:""}:fxAnimAt(c,t,W);
    var trExtraTf=(fxA.dx||fxA.dy||fxA.sc!==1)?(" translate("+fxA.dx.toFixed(1)+"px,"+fxA.dy.toFixed(1)+"px) scale("+fxA.sc.toFixed(4)+")"):"",trExtraOp=1,trExtraFl=fxA.fl||"";
    if(c.transition&&c.transition!=="cut"&&trP<1){
      if(c.transition==="fade"){trExtraOp=trP}
      else if(c.transition==="zoomIn"){var zs=1.28-0.28*trP;trExtraTf+=" scale("+zs.toFixed(3)+")"}
      else if(c.transition==="slideLeft"){trExtraTf+=" translateX("+((1-trP)*22).toFixed(1)+"%)"}
      else if(c.transition==="flash"){trExtraFl+=" brightness("+(1+(1-trP)*2.2).toFixed(2)+")"}
      else if(c.transition==="blur"){trExtraFl+=" blur("+((1-trP)*10).toFixed(1)+"px)"}
      else if(c.transition==="glitch"){trExtraTf+=" translateX("+(Math.sin(trP*40)*(1-trP)*12).toFixed(1)+"px)";trExtraFl+=" hue-rotate("+(Math.round((1-trP)*90))+"deg) contrast(1.4)"}
    }
    box.style.width=(c.kind==="audio"?"44%":(c.kind==="text"?"90%":"100%"));
    box.style.height=(c.kind==="image"||c.kind==="overlay"||c.kind==="video")?"100%":"auto";
    box.style.opacity=((c.opacity==null?100:+c.opacity)/100)*layerFadeMul(c,t)*trExtraOp;
    box.style.transform="translate(-50%,-50%) scale("+sx+","+sy+") rotate("+(+c.rotation||0)+"deg)"+trExtraTf;
    var maskInfo=clipMaskStyle(c.mask);
    box.style.clipPath=maskInfo.clipPath||"";
    box.style.webkitClipPath=maskInfo.clipPath||"";
    if(cropKindOk(c)){
      var cL2=Math.max(0,Math.min(92,+c.cropL||0)),cT2=Math.max(0,Math.min(92,+c.cropT||0)),cR2=Math.max(0,Math.min(92,+c.cropR||0)),cB2=Math.max(0,Math.min(92,+c.cropB||0));
      var cropClip=(cL2||cT2||cR2||cB2)?("inset("+cT2+"% "+cR2+"% "+cB2+"% "+cL2+"%)"):"";
      for(var ck=0;ck<box.children.length;ck++){var kel=box.children[ck];if(kel.tagName==="IMG"||kel.tagName==="VIDEO"||kel.tagName==="IFRAME"||kel.className==="edLayerAud"){kel.style.clipPath=cropClip;kel.style.webkitClipPath=cropClip}}
    }
    if(inner&&(inner.tagName==="IMG"||inner.tagName==="VIDEO"||inner.className==="edLayerAud")){
      try{
        var baseFl=buildClipFilter(c);
        inner.style.filter=(baseFl+(trExtraFl||"")+(maskInfo.extraFilter||"")).trim();
      }catch(e){}
    }
    if(m.vig===undefined){m.vig=box.querySelector(".edVig");m.grn=box.querySelector(".edGrain")}
    if(m.vig){
      var vigOn=!edHoldOriginal&&(+c.vignette||0)!==0;
      m.vig.style.display=vigOn?"block":"none";
      if(vigOn){var vv=+c.vignette||0,va=Math.min(1,Math.abs(vv)/100);m.vig.style.background=vv>0?("radial-gradient(ellipse at center, transparent 52%, rgba(0,0,0,"+(0.85*va).toFixed(2)+") 100%)"):("radial-gradient(ellipse at center, transparent 55%, rgba(255,255,255,"+(0.7*va).toFixed(2)+") 100%)");if(typeof cropClip!=="undefined"&&cropClip){m.vig.style.clipPath=cropClip;m.vig.style.webkitClipPath=cropClip}}
    }
    if(m.grn){
      var grnOn=!edHoldOriginal&&(+c.grainAdj||0)!==0;
      m.grn.style.display=grnOn?"block":"none";
      if(grnOn){m.grn.style.opacity=(Math.abs(+c.grainAdj||0)/100*0.55).toFixed(2);if(typeof cropClip!=="undefined"&&cropClip){m.grn.style.clipPath=cropClip;m.grn.style.webkitClipPath=cropClip}}
    }
    if(c.kind==="text"&&inner&&inner.className==="edLayerTxt"){
      inner.style.fontSize=Math.max(8,(+c.fontSize||28)*W/640)+"px";
      inner.style.fontFamily=c.fontFamily||"Inter, system-ui, sans-serif";
      inner.style.fontWeight=c.bold===false?"500":"800";
      inner.style.color=c.color||"#fff";
      inner.style.textAlign=c.textAlign||"center";
      inner.style.justifyContent=c.textAlign==="left"?"flex-start":(c.textAlign==="right"?"flex-end":"center");
      inner.style.background=c.textBg||"transparent";
      inner.style.borderRadius=c.textBg?"10px":"0";
      inner.style.padding=c.textBg?"6px 12px":"4px";
      inner.style.webkitTextStroke=c.strokeColor&&c.strokeColor!=="none"?(Math.max(0.5,W/700)+"px "+c.strokeColor):"";
      inner.style.textShadow=c.textShadow===false?"none":"0 2px 10px rgba(0,0,0,.85)";
      var rawTxt=c.uppercase?String(c.text||"").toUpperCase():String(c.text||"");
      var localT=Math.max(0,t-(+c.start||0));
      var durT=Math.max(0.2,+c.dur||1);
      if(c.anim==="typewriter"){
        var frac=Math.min(1,localT/Math.min(durT*0.75,1.8));
        inner.textContent=rawTxt.slice(0,Math.max(1,Math.ceil(rawTxt.length*frac)));
      }else{
        inner.textContent=rawTxt;
      }
      var animT=Math.min(1,localT/0.26);
      if(c.anim==="pop"){var pSc=animT<0.7?(0.78+0.28*(animT/0.7)):(1.06-0.06*((animT-0.7)/0.3));inner.style.transform="scale("+pSc.toFixed(3)+")"}
      else if(c.anim==="slideUp"){inner.style.transform="translateY("+((1-animT)*14).toFixed(1)+"px)"}
      else if(c.anim==="zoomIn"){inner.style.transform="scale("+(1.22-0.22*animT).toFixed(3)+")"}
      else if(c.anim==="bounce"){inner.style.transform="translateY("+(-Math.sin(animT*Math.PI)*10*(1-animT)).toFixed(1)+"px)"}
      else{inner.style.transform=""}
      if(c.anim==="fade")box.style.opacity=(((c.opacity==null?100:+c.opacity)/100)*layerFadeMul(c,t)*animT);
      if(c.anim==="karaoke")inner.style.textShadow="0 0 14px rgba(129,140,248,.95),0 2px 10px rgba(0,0,0,.95)";
    }
    if(inner&&inner.tagName==="VIDEO"){syncVideo(inner,c,t)}
    if(m.media&&m.media.tagName==="AUDIO"){syncAudio(m.media,c,t,on)}
  })(layers[li])}
  try{paintCropGuide()}catch(e){}
}
function syncVideo(v,c,t){
  var rate=Math.max(0.1,Math.min(100,+c.speed||1));
  try{v.playbackRate=rate;v.preservesPitch=!c.pitch;v.mozPreservesPitch=v.webkitPreservesPitch=!c.pitch;v.volume=Math.max(0,Math.min(1,((c.volume==null?100:+c.volume)/100)*layerFadeMul(c,t)))}catch(e){}
  var want=(+c.mediaOffset||0)+Math.max(0,(t-(+c.start||0))*rate);
  if(isFinite(v.duration)&&v.duration>0)want=Math.min(want,Math.max(0,v.duration-0.02));
  v._edWant=want;
  var nowTs=performance.now();
  if(edPlay.playing){
    if(v.readyState>=1&&!v.seeking&&Math.abs((v.currentTime||0)-want)>0.85&&(nowTs-(v._edLastSeekAt||0))>1200){
      v._edLastSeekAt=nowTs;
      try{v.currentTime=want}catch(e){}
    }
    if(v.paused&&!v.ended&&(nowTs-(v._edLastPlayAt||0))>250){
      v._edLastPlayAt=nowTs;
      var pr=v.play();
      if(pr&&pr.catch){
        pr.catch(function(err){
          if(err&&err.name==="NotAllowedError"&&!v.muted){
            try{v.muted=true;v.play().catch(function(){})}catch(e){}
          }
        });
      }
    }
  }else{
    if(!v.paused){try{v.pause()}catch(e){}}
    var tol=edScrubbing?0.08:0.04;
    if(v.readyState>=1&&!v.seeking&&Math.abs((v.currentTime||0)-want)>tol){
      v._edLastSeekAt=nowTs;
      try{
        if(edScrubbing&&typeof v.fastSeek==="function"&&Math.abs((v.currentTime||0)-want)>0.45)v.fastSeek(want);
        else v.currentTime=want;
      }catch(e){}
    }
  }
}
function syncAudio(a,c,t,on){
  var rate=Math.max(0.1,Math.min(100,+c.speed||1));
  try{a.playbackRate=rate;a.preservesPitch=!c.pitch;a.mozPreservesPitch=a.webkitPreservesPitch=!c.pitch;a.volume=Math.max(0,Math.min(1,((c.volume==null?100:+c.volume)/100)*layerFadeMul(c,t)))}catch(e){}
  var want=(+c.mediaOffset||0)+Math.max(0,(t-(+c.start||0))*rate);
  if(isFinite(a.duration)&&a.duration>0)want=Math.min(want,Math.max(0,a.duration-0.02));
  a._edWant=want;
  var nowTs=performance.now();
  if(edPlay.playing&&on){
    if(a.readyState>=1&&!a.seeking&&Math.abs((a.currentTime||0)-want)>0.85&&(nowTs-(a._edLastSeekAt||0))>1200){
      a._edLastSeekAt=nowTs;
      try{a.currentTime=want}catch(e){}
    }
    if(a.paused&&!a.ended&&(nowTs-(a._edLastPlayAt||0))>250){
      a._edLastPlayAt=nowTs;
      var q=a.play();if(q&&q.catch){q.catch(function(){})}
    }
  }else{
    if(!a.paused){try{a.pause()}catch(e){}}
    if(on&&a.readyState>=1&&!a.seeking&&Math.abs((a.currentTime||0)-want)>0.15){
      a._edLastSeekAt=nowTs;
      try{a.currentTime=want}catch(e){}
    }
  }
}
function paintLayerPos(c){var m=edElMap[c.id];if(!m)return;m.box.style.left=c.x+"%";m.box.style.top=c.y+"%"}
function markSel(){var E=ed();Object.keys(edElMap).forEach(function(id){var m=edElMap[id];if(m)m.box.classList.toggle("sel",id===E.sel)})}
function onLayerPointer(ev){var d=ev.currentTarget,id=d.dataset.lid;var E=ed();var c=null;edLayers().forEach(function(x){if(x.id===id)c=x});if(E.sel!==id){E.sel=id;if(c)edActiveLane=laneIdForClip(c);save();markSel();renderTimeline();if(edActiveSub)renderToolOverlay()}if(ev.button!=null&&ev.button!==0)return;if(c&&isLaneLocked(laneIdForClip(c))){toast("Layer is locked");return}ev.preventDefault();var st=document.getElementById("edStage"),r=st.getBoundingClientRect(),sx=ev.clientX,sy=ev.clientY,moved=false;if(!c)return;var ox=+c.x,oy=+c.y;var mv=function(e2){var dx=(e2.clientX-sx)/r.width*100,dy=(e2.clientY-sy)/r.height*100;if(!moved&&Math.abs(e2.clientX-sx)+Math.abs(e2.clientY-sy)>3){edPushHist();moved=true}c.x=Math.round((ox+dx)*10)/10;c.y=Math.round((oy+dy)*10)/10;paintLayerPos(c)};var up=function(){window.removeEventListener("pointermove",mv);window.removeEventListener("pointerup",up);if(moved){save();if(edActiveSub)renderToolOverlay()}paintStage()};window.addEventListener("pointermove",mv);window.addEventListener("pointerup",up)}
/* fixed playhead: it never moves — scrub by dragging the ruler or scrolling the lanes (see scroll listener below) */
function seekFromRect(clientX,el){var r=el.getBoundingClientRect();edSeek(xToT(clientX-r.left),true)}
function fmtMS(t){t=Math.max(0,+t||0);var m=Math.floor(t/60),s=Math.floor(t%60);return (m<10?"0"+m:""+m)+":"+(s<10?"0"+s:""+s)}
var edHist={u:[],r:[]};
function edSnap(){try{return JSON.stringify({clips:ed().clips,sel:ed().sel,videoTracks:ed().videoTracks,laneMeta:ed().laneMeta})}catch(e){return null}}
function edPushHist(){var x=edSnap();if(!x)return;var u=edHist.u;if(u.length&&u[u.length-1]===x)return;u.push(x);if(u.length>60)u.shift();edHist.r.length=0;paintHistBtns()}
function edRestore(x){try{var o=JSON.parse(x);ed().clips=o.clips||[];ed().sel=o.sel||null;if(Array.isArray(o.videoTracks))ed().videoTracks=o.videoTracks;if(o.laneMeta&&typeof o.laneMeta==="object")ed().laneMeta=o.laneMeta;(ed().clips||[]).forEach(normLayer);save();renderEditor()}catch(e){}}
function edUndo(){if(!edHist.u.length)return;var c=edSnap();if(c)edHist.r.push(c);edRestore(edHist.u.pop());paintHistBtns()}
function edRedo(){if(!edHist.r.length)return;var c=edSnap();if(c)edHist.u.push(c);edRestore(edHist.r.pop());paintHistBtns()}
function paintHistBtns(){var u=document.getElementById("edUndoBtn"),r=document.getElementById("edRedoBtn");if(u)u.disabled=!edHist.u.length;if(r)r.disabled=!edHist.r.length;var wu=document.getElementById("wsUndoBtn"),wr=document.getElementById("wsRedoBtn");if(wu)wu.disabled=!edHist.u.length;if(wr)wr.disabled=!edHist.r.length}
function edExport(){var b=document.getElementById("edExportBtn");if(b)b.click()}
var edSafeOn=false;
function edDuplicateSel(){var c=edSel();if(!c){toast("Select a layer on timeline first");return}if(isLaneLocked(laneIdForClip(c))){toast("Layer is locked");return}edPushHist();var E=ed();var x=JSON.parse(JSON.stringify(c));x.id=uid();x.name=(c.name||"layer")+" copy";x.start=Math.round(((+c.start||0)+(+c.dur||0))*10)/10;E.clips.push(normLayer(x));E.sel=x.id;active().updated=now();save();renderEditor();toast("Duplicated")}
function edDeleteSel(){
  var c=edSel();
  if(!c){toast("Select a layer on timeline first");return}
  if(isLaneLocked(laneIdForClip(c))){toast("Layer is locked");return}
  edPanDidDrag=false;edScrubbing=false;closeLaneQuickBar();
  edPushHist();
  var E=ed();
  E.clips=E.clips.filter(function(x){return x.id!==c.id});
  if(E.sel===c.id)E.sel=null;
  if(edActiveSub&&edActiveSub!=="media"&&edActiveSub!=="layers"&&edActiveSub!=="aspect"){
    edActiveSub=null;
    var ov=document.getElementById("edToolOverlay");if(ov)ov.classList.add("hidden");
  }
  active().updated=now();save();renderEditor();toast("Deleted");
}
function edSplitSel(){
  var t=edPlay.t,c=edSel();
  var inRange=function(x){return x&&!isLaneLocked(laneIdForClip(x))&&t>(+x.start||0)+0.05&&t<(+x.start||0)+(+x.dur||0)-0.05};
  if(!inRange(c)){
    var ls=edLayers();
    c=null;
    for(var i=ls.length-1;i>=0;i--){if(laneIdForClip(ls[i])===edActiveLane&&inRange(ls[i])){c=ls[i];break}}
    if(!c){for(var j=ls.length-1;j>=0;j--){if(inRange(ls[j])){c=ls[j];break}}}
  }
  if(!c){toast("Move the playhead inside an unlocked clip to split");return}
  var E=ed();edPushHist();
  var origStart=+c.start||0,origDur=+c.dur||0,rate=Math.max(0.1,Math.min(100,+c.speed||1));
  var splitAt=Math.round(t*100)/100;
  var leftDur=Math.max(0.05,Math.round((splitAt-origStart)*100)/100);
  var rightDur=Math.max(0.05,Math.round((origStart+origDur-splitAt)*100)/100);
  var second=JSON.parse(JSON.stringify(c));
  second.id=uid();
  second.name=(c.name||"layer")+" (2)";
  second.start=splitAt;
  second.dur=rightDur;
  second.mediaOffset=Math.round(((+c.mediaOffset||0)+leftDur*rate)*1000)/1000;
  c.dur=leftDur;
  E.clips.push(normLayer(second));
  E.sel=second.id;
  edActiveLane=laneIdForClip(second);
  active().updated=now();save();renderEditor();toast("Clip split at "+fmtHund(splitAt));
}
var edWaveCache={},edAC=null;
function edPseudoPeaks(id){var h=7;for(var i=0;i<id.length;i++)h=(h*31+id.charCodeAt(i))>>>0;var a=[];for(var i=0;i<56;i++){h=(h*1103515245+12345)>>>0;var r=((h>>>8)%1000)/1000;a.push(0.16+0.84*Math.abs(Math.sin(i*0.9+h%13)*(0.3+0.7*r)))}return a}
function edPeaks(c){if(edWaveCache[c.id])return edWaveCache[c.id];var p=edPseudoPeaks(c.id||"x");edWaveCache[c.id]=p;var src=clipSrc(c),m=clipMedia(c);if(src&&(src.indexOf("data:audio")===0||(!m||!m.size||m.size<=40*1024*1024)))edDecodeWave(c,src);return p}
function edDecodeWave(c,srcUrl){try{var u=srcUrl||clipSrc(c);if(!u)return;var m=clipMedia(c);if(m&&m.size>40*1024*1024)return;var Ctx=window.AudioContext||window.webkitAudioContext;if(!Ctx)return;var ctx=edAC||(edAC=new Ctx());try{if(ctx.state==="suspended")ctx.resume()}catch(e){}fetch(u).then(function(r){return r.arrayBuffer()}).then(function(ab){return ctx.decodeAudioData(ab)}).then(function(buf){try{var d=buf.getChannelData(0),o=[],step=Math.max(1,Math.floor(d.length/56));for(var i=0;i<56;i++){var m2=0;for(var j=i*step;j<Math.min(d.length,(i+1)*step);j+=Math.max(1,Math.floor(step/24))){var v=Math.abs(d[j]);if(v>m2)m2=v}o.push(Math.max(0.06,Math.min(1,m2*1.5)))}edWaveCache[c.id]=o;paintWaves(c.id,o)}catch(e){}}).catch(function(){})}catch(e){}}
function paintWaves(id,peaks){try{var bs=document.querySelectorAll('#edLanes [data-lid="'+id+'"] .edWave');for(var k=0;k<bs.length;k++){var bars=bs[k].children;for(var i=0;i<bars.length&&i<peaks.length;i++)bars[i].style.height=Math.max(3,Math.round(peaks[i]*100))+"%"}}catch(e){}}
var edQuickBarLaneId=null;
function closeLaneQuickBar(){
  edQuickBarLaneId=null;
  var ex=document.getElementById("edLaneQuickBarEl");
  if(ex)ex.remove();
}
function openLaneQuickBar(L,anchorEl){
  var same=edQuickBarLaneId===L.id&&document.getElementById("edLaneQuickBarEl");
  closeLaneQuickBar();
  if(same)return;
  edQuickBarLaneId=L.id;
  var bar=document.createElement("div");
  bar.id="edLaneQuickBarEl";
  bar.className="edLaneQuickBar";
  var lbl=document.createElement("span");lbl.className="edLaneQuickLbl";lbl.textContent=L.label;bar.appendChild(lbl);
  var mkBtn=function(icoName,title,cls,fn){
    var b=document.createElement("button");
    b.className="edLaneQBtn"+(cls?" "+cls:"");
    b.title=title;b.innerHTML=icon(icoName,15);
    b.onclick=function(ev){ev.stopPropagation();fn()};
    bar.appendChild(b);
    return b;
  };
  // Rename layer
  mkBtn("edit","Rename layer","",async function(){
    closeLaneQuickBar();
    var v=await askText("Rename layer","Layer name",L.label,"Save");
    if(v==null)return;
    edPushHist();
    edSetLaneMeta(L.id,{label:v.trim()});
    renderTimeline();
    toast("Renamed layer");
  });
  // Edit / Open layer settings
  mkBtn("sliders","Edit layer settings","",function(){
    closeLaneQuickBar();
    if(L.isVideo){edUploadTargetTrack=L.id;openToolSub("edit",edLayers().some(L.match)?"transform":"media");return}
    if(L.isOverlay){edUploadTargetTrack="overlay";openToolSub("overlay",edLayers().some(L.match)?"transform":"media");return}
    if(L.id==="A1"){openToolSub("audio","voiceover");return}
    if(L.id==="T1"){openToolSub("text","text_edit");return}
    if(L.id==="FX"){openToolSub("effects","fx_presets");return}
    if(L.id==="ADJ"){openToolSub("filters","filter_presets");return}
  });
  // Lock / Unlock
  var locked=isLaneLocked(L.id);
  mkBtn(locked?"lock":"unlock",locked?"Unlock layer":"Lock layer",locked?"on":"",function(){
    edPushHist();
    edSetLaneMeta(L.id,{locked:!locked});
    closeLaneQuickBar();
    renderTimeline();
    toast(!locked?"Layer locked":"Layer unlocked");
  });
  // Hide/Show or Mute/Unmute
  var isAud=!!L.isAudio;
  var off=isAud?isLaneMuted(L.id):isLaneHidden(L.id);
  mkBtn(isAud?(off?"volumeOff":"volume"):(off?"eyeOff":"eye"),isAud?(off?"Unmute audio layer":"Mute audio layer"):(off?"Show layer":"Hide layer"),off?"on":"",function(){
    edPushHist();
    edSetLaneMeta(L.id,isAud?{muted:!off}:{hidden:!off});
    closeLaneQuickBar();
    renderTimeline();paintStage();
    toast(isAud?(!off?"Audio muted":"Audio unmuted"):(!off?"Layer hidden":"Layer visible"));
  });
  // Duplicate layer / clips
  mkBtn("duplicate","Duplicate layer","",function(){
    closeLaneQuickBar();
    var E=ed(),ls=edLayers().filter(L.match);
    if(L.isVideo){
      edPushHist();
      var nid=edAddVideoTrack();
      edSetLaneMeta(nid,{label:L.label+" Copy"});
      ls.forEach(function(c){
        var cp=JSON.parse(JSON.stringify(c));
        cp.id=uid();cp.track=nid;cp.name=(c.name||"clip")+" copy";
        E.clips.push(normLayer(cp));
      });
      active().updated=now();save();renderEditor();
      toast("Duplicated into "+edLaneMeta(nid).label);
      return;
    }
    if(!ls.length){toast("No clips on "+L.label+" to duplicate");return}
    edPushHist();
    var maxE=0;ls.forEach(function(c){var e2=(+c.start||0)+(+c.dur||0);if(e2>maxE)maxE=e2});
    var minS=Math.min.apply(null,ls.map(function(c){return +c.start||0}));
    ls.forEach(function(c){
      var cp=JSON.parse(JSON.stringify(c));
      cp.id=uid();cp.start=Math.round((maxE+((+c.start||0)-minS))*10)/10;
      cp.name=(c.name||"layer")+" copy";
      E.clips.push(normLayer(cp));
    });
    active().updated=now();save();renderEditor();
    toast("Duplicated "+ls.length+" clip(s)");
  });
  // Delete layer / clear clips
  mkBtn("trash",L.isExtraVideo?"Delete video layer":"Clear clips on layer","danger",async function(){
    closeLaneQuickBar();
    if(isLaneLocked(L.id)){toast("Unlock this layer before deleting");return}
    var E=ed(),hasClips=edLayers().some(L.match);
    if(hasClips){
      var ok=await askConfirm(L.isExtraVideo?"Delete "+L.label+"?":"Clear "+L.label+"?",L.isExtraVideo?"Remove this video layer and its clips?":"Delete all clips on this layer?",L.isExtraVideo?"Delete":"Clear");
      if(!ok)return;
    }
    edPanDidDrag=false;edScrubbing=false;closeLaneQuickBar();
    edPushHist();
    E.clips=(E.clips||[]).filter(function(c){return !L.match(c)});
    if(E.sel&&!E.clips.some(function(c){return c.id===E.sel}))E.sel=null;
    if(L.isExtraVideo){
      E.videoTracks=edVideoTracks().filter(function(tid){return tid!==L.id});
      if(E.laneMeta)delete E.laneMeta[L.id];
      if(edActiveLane===L.id)edActiveLane="V1";
      if(edUploadTargetTrack===L.id)edUploadTargetTrack="V1";
    }
    if(!E.sel&&edActiveSub&&edActiveSub!=="media"&&edActiveSub!=="layers"&&edActiveSub!=="aspect"){
      edActiveSub=null;
      var ov=document.getElementById("edToolOverlay");if(ov)ov.classList.add("hidden");
    }
    active().updated=now();save();renderEditor();
    toast(L.isExtraVideo?"Removed "+L.label:"Cleared "+L.label);
  });
  document.body.appendChild(bar);
  var r=anchorEl.getBoundingClientRect();
  var br=bar.getBoundingClientRect();
  var left=Math.min(window.innerWidth-br.width-8,r.right+8);
  var top=Math.max(8,Math.min(window.innerHeight-br.height-8,r.top+(r.height-br.height)/2));
  bar.style.left=Math.max(8,left)+"px";
  bar.style.top=top+"px";
}
document.addEventListener("pointerdown",function(e){
  var qb=document.getElementById("edLaneQuickBarEl");
  if(!qb)return;
  if(qb.contains(e.target))return;
  if(e.target.closest&&e.target.closest("#edTrackRail .edRailCell"))return;
  closeLaneQuickBar();
});
document.addEventListener("keydown",function(e){if(e.key==="Escape")closeLaneQuickBar()});
function renderTrackRail(){
  var rail=document.getElementById("edTrackRail");if(!rail)return;rail.innerHTML="";
  var top=document.createElement("div");top.className="edRailTop";top.textContent="LAYERS";rail.appendChild(top);
  var layers=edLayers(),laneList=edLanes();
  var coverClip=null;layers.forEach(function(c){if(!coverClip&&(c.kind==="image"||c.kind==="video")&&clipThumb(c)&&(c.track||"V1")==="V1")coverClip=c});
  laneList.forEach(function(L){
    var isAct=edActiveLane===L.id;
    var locked=isLaneLocked(L.id);
    var mutedOff=L.isAudio?isLaneMuted(L.id):isLaneHidden(L.id);
    var cell=document.createElement("button");
    cell.className="edRailCell "+L.cls+(isAct?" active expanded":"")+(locked?" locked":"")+(mutedOff?" muted":"");
    cell.dataset.laneId=L.id;
    cell.title=L.label+" · Click for quick actions";
    var ico=document.createElement("div");ico.className="edRailIco";
    var covTh=L.id==="V1"&&coverClip?clipThumb(coverClip):"";
    if(covTh){
      var th=document.createElement("img");th.src=covTh;th.draggable=false;ico.appendChild(th);
    }else{ico.innerHTML=icon(L.icon,15)}
    cell.appendChild(ico);
    var lb=document.createElement("span");lb.className="edRailLbl";lb.textContent=L.label;cell.appendChild(lb);
    if(locked||mutedOff){
      var bd=document.createElement("div");bd.className="edRailBadges";
      if(locked){var b1=document.createElement("span");b1.className="edRailBadge";b1.innerHTML=icon("lock",9);bd.appendChild(b1)}
      if(mutedOff){var b2=document.createElement("span");b2.className="edRailBadge off";b2.innerHTML=icon(L.isAudio?"volumeOff":"eyeOff",9);bd.appendChild(b2)}
      cell.appendChild(bd);
    }
    cell.onclick=function(ev){
      ev.stopPropagation();
      edSetActiveLane(L.id,true);
      openLaneQuickBar(L,cell);
    };
    rail.appendChild(cell);
  });
  var addBtn=document.createElement("button");
  addBtn.className="edRailAdd";
  addBtn.title="Add another bottom Video layer";
  addBtn.innerHTML=icon("plus",13)+"<span>Video</span>";
  addBtn.onclick=function(){closeLaneQuickBar();edAddVideoTrack()};
  rail.appendChild(addBtn);
}
function updateZoomLabel(){
  var zl=document.getElementById("edZoomLbl");
  if(zl)zl.textContent=Math.round((edPxSec/48)*100)+"%";
}
function edZoomAt(nextPxSec,clientX){
  var sc=document.getElementById("edTlScroll"),body=document.getElementById("edTlBody");
  var clamped=Math.max(8,Math.min(260,Math.round(nextPxSec*10)/10));
  if(Math.abs(clamped-edPxSec)<0.1)return;
  var anchorT=edPlay.t,anchorOff=null;
  if(sc&&body){
    var sr=sc.getBoundingClientRect(),br=body.getBoundingClientRect();
    var cx=(clientX!=null&&isFinite(clientX))?clientX:(sr.left+70+(sr.width-70)*0.35);
    anchorOff=cx-sr.left;
    anchorT=xToT(cx-br.left);
  }
  edPxSec=clamped;
  renderTimeline();
  if(sc&&anchorOff!=null){
    var sr2=sc.getBoundingClientRect(),br2=body.getBoundingClientRect();
    var bodyOff=br2.left-sr2.left+sc.scrollLeft;
    edProgrammaticScroll=true;
    edProgScrollX=Math.max(0,bodyOff+tToX(anchorT)-anchorOff);
    sc.scrollLeft=edProgScrollX;
  }
}
function renderTimeline(){
  var lanes=document.getElementById("edLanes"),ruler=document.getElementById("edRuler"),body=document.getElementById("edTlBody");
  if(!lanes||!ruler||!body)return;
  var laneList=edLanes();
  if(!laneList.some(function(l){return l.id===edActiveLane}))edActiveLane="V1";
  renderTrackRail();
  syncQuickAddBtn();
  syncCoverAddBtn();
  updateZoomLabel();
  var total=edTotal();
  var scrollEl=document.getElementById("edTlScroll");
  var viewW=(scrollEl&&scrollEl.clientWidth>0)?scrollEl.clientWidth:320;
  var fitW=Math.max(280,viewW-62);
  /* trailing room ends exactly at total: max scroll parks the fixed playhead pin at
     the end with no dead overscroll (playhead never drifts into the layer rail) */
  edLayoutPlayhead();
  var trail=Math.max(0,viewW-edPinX);
  var W=Math.max(fitW,TIMELINE_PAD_L+total*edPxSec+trail);
  try{edLastTlViewW=viewW}catch(e){}
  body.style.width=W+"px";
  ruler.innerHTML="";
  var minStep=Math.max(0.5,Math.ceil(total/180));
  var cand=[0.5,1,2,5,10,15,30,60,120,300,600];
  var step=cand[cand.length-1];
  for(var si=0;si<cand.length;si++){if(cand[si]>=minStep&&cand[si]*edPxSec>=44){step=cand[si];break}}
  for(var x=0;x<=total+1e-6;x+=step){
    var tk=document.createElement("div");tk.className="edTick";
    tk.style.left=tToX(x)+"px";
    tk.textContent=step<1?fmtHund(x).slice(0,7):fmtMS(x);
    ruler.appendChild(tk);
  }
  /* end-cap tick: when the exact total falls between labeled steps, mark the true end */
  var lastStepTop=Math.floor(total/step)*step;
  if((total-lastStepTop)*edPxSec>=14){var ck=document.createElement("div");ck.className="edTick";ck.style.left=tToX(total)+"px";ck.style.fontWeight="800";ck.textContent=fmtHund(total);ruler.appendChild(ck)}
  /* fixed playhead: scrub by scrolling the lanes — no ruler/playhead dragging */
  lanes.innerHTML="";
  var E=ed(),hasSel=!!E.sel,layers=edLayers();
  laneList.forEach(function(L){
    var isAct=edActiveLane===L.id;
    var locked=isLaneLocked(L.id);
    var mutedOff=L.isAudio?isLaneMuted(L.id):isLaneHidden(L.id);
    var lane=document.createElement("div");
    lane.className="edLane "+L.cls+(hasSel?" hasSel":"")+(isAct?" expanded":"")+(locked?" locked":"")+(mutedOff?" muted":"");
    lane.dataset.laneId=L.id;
    if(L.isVideo||L.isOverlay)lane.dataset.acceptsVideo="1";
    var maxEnd=0;
    layers.forEach(function(c){if(!L.match(c))return;var end=(+c.start||0)+(+c.dur||0);if(end>maxEnd)maxEnd=end;lane.appendChild(edBuildBlock(c,E.sel===c.id))});
    if(isAct&&edLaneAcceptsPlus(L.id)){
      var pb=document.createElement("button");pb.className="edTrackPlus";
      pb.title="Add to "+L.label;
      pb.style.left=Math.max(tToX(0),tToX(maxEnd)+10)+"px";pb.innerHTML=icon("plus",15);
      pb.onclick=function(ev){
        ev.stopPropagation();
        triggerAddForLane(L.id);
      };
      lane.appendChild(pb);
    }
    lane.addEventListener("click",function(ev){
      if(ev.target!==lane)return;
      if(edPanDidDrag){edPanDidDrag=false;return}
      closeLaneQuickBar();
      edSetActiveLane(L.id,true);
    });
    lanes.appendChild(lane);
  });
  var addRow=document.createElement("div");
  addRow.className="edLaneAddRow";
  addRow.dataset.laneId="NEW_VID";
  addRow.dataset.acceptsVideo="1";
  addRow.textContent="+ Add video layer (or drag a video clip here)";
  addRow.onclick=function(){if(edPanDidDrag){edPanDidDrag=false;return}edAddVideoTrack()};
  lanes.appendChild(addRow);
  paintPlayhead();updateTimeEl();paintHistBtns();
}
function edBuildBlock(c,sel){
  var clsKind=c.track==="overlay"?"overlay":c.kind;
  var b=document.createElement("div");b.className="edBlock k-"+clsKind+(sel?" sel":"");
  b.style.left=tToX(+c.start||0)+"px";
  b.style.width=Math.max(22,(+c.dur||0)*edPxSec)+"px";
  b.title=(c.name||c.kind)+" - "+fmtMS(c.start)+" +"+(+c.dur||0).toFixed(1)+"s";
  b.dataset.lid=c.id;
  var inner=document.createElement("div");inner.className="edBlockIn";
  var frs=(c.kind==="video"||c.kind==="image"||c.kind==="overlay"||c.kind==="youtube")?clipFrames(c):[];
  if(frs.length){
    var f=document.createElement("div");f.className="edFilm";
    var pxW=Math.max(22,(+c.dur||0)*edPxSec);
    var q=Math.max(1,Math.min(8,Math.round(pxW/56)));
    for(var i=0;i<q;i++){var th=document.createElement("img");th.src=frs[i%frs.length];th.draggable=false;th.alt="";th.onerror=function(){try{this.remove()}catch(e){}};f.appendChild(th)}
    inner.appendChild(f);
  }else if(c.kind==="audio"){
    var w=document.createElement("div");w.className="edWave";var pk=edPeaks(c);
    for(var k=0;k<pk.length;k++){var bar=document.createElement("i");bar.style.height=Math.max(3,Math.round(pk[k]*100))+"%";w.appendChild(bar)}
    inner.appendChild(w);
  }else{
    var tx=document.createElement("span");tx.className="edBlockTx";
    tx.textContent=(c.kind==="text"?(c.text||c.name||"caption"):(c.name||c.kind||"")).slice(0,40);
    inner.appendChild(tx);
  }
  b.appendChild(inner);
  var tagTxt="";
  if(c.fx&&c.fx!=="none"&&ED_FXN[c.fx]&&c.kind!=="effect"&&c.kind!=="filter")tagTxt=ED_FXN[c.fx];
  else if(c.speed&&+c.speed!==1)tagTxt=c.speed+"x";
  if(tagTxt){var fxb=document.createElement("span");fxb.className="edFx";fxb.textContent=tagTxt;b.appendChild(fxb)}
  if(c.kind!=="text"&&c.kind!=="effect"&&c.kind!=="filter"){var lb=document.createElement("span");lb.className="edBlockLb";lb.textContent=(c.name||c.kind||"").slice(0,18);b.appendChild(lb)}
  if(sel){var hl=document.createElement("span");hl.className="edHdl L";b.appendChild(hl);var hr=document.createElement("span");hr.className="edHdl R";b.appendChild(hr)}
  b.addEventListener("pointerdown",onBlockPointer);
  return b;
}
function paintPlayhead(){
  var pt=document.getElementById("edPlayheadTime");
  if(pt)pt.textContent=fmtHund(edPlay.t);
}
function paintBlockGeom(c){var lanes=document.getElementById("edLanes");if(!lanes)return;var bs=lanes.querySelectorAll('[data-lid="'+c.id+'"]');for(var i=0;i<bs.length;i++){bs[i].style.left=tToX(+c.start||0)+"px";bs[i].style.width=Math.max(22,(+c.dur||0)*edPxSec)+"px"}}
function showSnapLine(t){var sl=document.getElementById("edSnapLineEl");if(!sl)return;if(t==null){sl.classList.add("hidden");return}sl.style.left=tToX(t)+"px";sl.classList.remove("hidden")}
function edSnapTargets(skipId){
  var pts=[0,edPlay.t];
  edLayers().forEach(function(x){if(x.id===skipId)return;pts.push(+x.start||0);pts.push((+x.start||0)+(+x.dur||0))});
  return pts;
}
function edSnapVal(val,pts,tol){
  var best=val,bestD=tol,hit=null;
  for(var i=0;i<pts.length;i++){var d=Math.abs(pts[i]-val);if(d<bestD){bestD=d;best=pts[i];hit=pts[i]}}
  return{val:Math.round(best*10)/10,hit:hit};
}
function onBlockPointer(ev){
  ev.stopPropagation();
  edPanDidDrag=false;
  closeLaneQuickBar();
  var el=ev.currentTarget,id=el.dataset.lid;
  var E=ed(),c=null;edLayers().forEach(function(x){if(x.id===id)c=x});if(!c)return;
  var clipLane=laneIdForClip(c);
  var selChanged=E.sel!==id;
  if(selChanged){
    E.sel=id;save();markSel();
    var all=document.querySelectorAll("#edLanes .edBlock");
    for(var qi=0;qi<all.length;qi++){
      var isThis=all[qi].dataset.lid===id;
      all[qi].classList.toggle("sel",isThis);
      var oldH=all[qi].querySelectorAll(".edHdl");
      for(var hi=0;hi<oldH.length;hi++)oldH[hi].remove();
      if(isThis){
        var hl=document.createElement("span");hl.className="edHdl L";all[qi].appendChild(hl);
        var hr=document.createElement("span");hr.className="edHdl R";all[qi].appendChild(hr);
      }
    }
    var lns=document.querySelectorAll("#edLanes .edLane");
    for(var li=0;li<lns.length;li++)lns[li].classList.add("hasSel");
    if(edActiveSub)renderToolOverlay();
  }
  var laneChanged=clipLane!==edActiveLane;
  if(!laneChanged)edSetActiveLane(clipLane,true);
  if(ev.button!=null&&ev.button!==0){if(laneChanged)edSetActiveLane(clipLane,true);return}
  if(isLaneLocked(clipLane)){if(laneChanged)edSetActiveLane(clipLane,true);toast("Layer is locked");return}
  ev.preventDefault();
  var rect=el.getBoundingClientRect(),off=ev.clientX-rect.left;
  var mode=off<14?"trimL":(off>rect.width-14?"trimR":"move");
  el.style.cursor=mode==="move"?"grabbing":"ew-resize";
  var sx=ev.clientX,sy=ev.clientY;
  var origS=+c.start||0,origD=+c.dur||0,origOff=+c.mediaOffset||0,origTrack=c.track||"V1",pushed=false;
  var canSwitchTrack=mode==="move"&&(c.kind==="video"||c.kind==="image"||c.kind==="overlay");
  var hoveredLaneId=null;
  var clearDropMarks=function(){
    var els=document.querySelectorAll("#edLanes .dropTarget");
    for(var di=0;di<els.length;di++)els[di].classList.remove("dropTarget");
  };
  var pts=edSnapTargets(id),tol=Math.max(0.08,8/edPxSec);
  var dragCap=edDragCap(id,origS+origD);
  var mv=function(e2){
    var dt=(e2.clientX-sx)/edPxSec;
    if(!pushed&&(Math.abs(e2.clientX-sx)>3||Math.abs(e2.clientY-sy)>6)){edPushHist();pushed=true}
    var snapHit=null;
    if(mode==="move"){
      var rawS=Math.max(0,origS+dt);
      var sL=edSnapVal(rawS,pts,tol),sR=edSnapVal(rawS+origD,pts,tol);
      if(sL.hit!=null&&(sR.hit==null||Math.abs(sL.hit-rawS)<=Math.abs(sR.hit-(rawS+origD)))){c.start=sL.val;snapHit=sL.hit}
      else if(sR.hit!=null){c.start=Math.max(0,Math.round((sR.val-origD)*10)/10);snapHit=sR.hit}
      else c.start=Math.round(rawS*10)/10;
      c.start=Math.min(c.start,Math.max(0,Math.round((dragCap-origD)*10)/10));
      if(canSwitchTrack&&Math.abs(e2.clientY-sy)>14){
        clearDropMarks();hoveredLaneId=null;
        var targets=document.querySelectorAll('#edLanes [data-accepts-video="1"]');
        for(var ti=0;ti<targets.length;ti++){
          var tr=targets[ti].getBoundingClientRect();
          if(e2.clientY>=tr.top&&e2.clientY<=tr.bottom){
            hoveredLaneId=targets[ti].dataset.laneId;
            if(hoveredLaneId!==clipLane)targets[ti].classList.add("dropTarget");
            break;
          }
        }
        el.style.zIndex="20";
        el.style.opacity="0.88";
      }else{
        clearDropMarks();hoveredLaneId=null;
      }
    }else if(mode==="trimR"){
      var rawE=Math.min(Math.max(origS+0.2,origS+origD+dt),dragCap);
      var srcMax=clipSrcMaxDur(c,origOff);
      if(srcMax>0)rawE=Math.min(rawE,origS+srcMax);
      var sE=edSnapVal(rawE,pts,tol);
      c.dur=Math.max(0.2,Math.round((sE.val-origS)*10)/10);snapHit=sE.hit;
    }else{
      var rawL=Math.max(0,Math.min(origS+origD-0.2,origS+dt));
      var sSt=edSnapVal(rawL,pts,tol);
      var ns=Math.max(0,Math.min(origS+origD-0.2,sSt.val));
      var rate=Math.max(0.1,Math.min(100,+c.speed||1));
      c.start=ns;c.dur=Math.round((origS+origD-ns)*10)/10;
      c.mediaOffset=Math.max(0,Math.round((origOff+(ns-origS)*rate)*1000)/1000);
      snapHit=sSt.hit;
    }
    showSnapLine(snapHit);
    paintBlockGeom(c);
  };
  var up=function(){
    window.removeEventListener("pointermove",mv);window.removeEventListener("pointerup",up);window.removeEventListener("pointercancel",up);
    el.style.cursor="";el.style.zIndex="";el.style.opacity="";showSnapLine(null);clearDropMarks();
    var trackChanged=false;
    if(canSwitchTrack&&hoveredLaneId&&hoveredLaneId!==clipLane){
      if(!pushed){edPushHist();pushed=true}
      if(hoveredLaneId==="NEW_VID"){
        var nid=edAddVideoTrack();
        if(c.kind==="overlay")c.kind="video";
        c.track=nid;edActiveLane=nid;trackChanged=true;
      }else if(hoveredLaneId==="OV"){
        c.track="overlay";edActiveLane="OV";trackChanged=true;
      }else{
        if(c.kind==="overlay")c.kind="video";
        c.track=hoveredLaneId;edActiveLane=hoveredLaneId;trackChanged=true;
      }
    }
    if(!trackChanged&&laneChanged)edSetActiveLane(clipLane,true);
    var dropLane=laneIdForClip(c);
    var freeS=freeSpotOnLane(edLayers(),dropLane,+c.start||0,+c.dur||0,c.id);
    if(freeS>(+c.start||0)+1e-6){c.start=freeS;if(!pushed){edPushHist();pushed=true}toast("Slid forward past overlapping clip")}
    if(pushed||trackChanged){save();buildStage();renderTimeline();paintStage();updateTimeEl();if(edActiveSub)renderToolOverlay()}
    else if(selChanged||laneChanged){renderTimeline()}
    else{paintBlockGeom(c)}
  };
  window.addEventListener("pointermove",mv);window.addEventListener("pointerup",up);window.addEventListener("pointercancel",up);
}
/* CapCut bottom scrollable tools & sub-tools */
var ED_TOOLS=[
{id:"edit",label:"Edit",icon:"split",subs:[
  {id:"split",label:"Split",icon:"split",action:function(){edSplitSel()}},
  {id:"volume",label:"Volume",icon:"volume",overlay:true},
  {id:"animation",label:"Animation",icon:"anim",overlay:true},
  {id:"fx_presets",label:"Effect",icon:"spark",overlay:true},
  {id:"delete",label:"Delete",icon:"trash",danger:true,action:function(){edDeleteSel()}},
  {id:"speed",label:"Speed",icon:"clock",overlay:true},
  {id:"crop",label:"Crop",icon:"crop",overlay:true},
  {id:"replace",label:"Replace",icon:"replace",overlay:true},
  {id:"overlay_go",label:"Overlay",icon:"layers",action:function(){openToolSub("overlay","media")}},
  {id:"adjust_all",label:"Adjust",icon:"sliders",overlay:true},
  {id:"filter_presets",label:"Filters",icon:"rings",overlay:true},
  {id:"quality",label:"Video quality",icon:"quality",overlay:true},
  {id:"opacity",label:"Opacity",icon:"eye",overlay:true},
  {id:"freeze",label:"Freeze",icon:"freeze",overlay:true},
  {id:"reverse",label:"Reverse",icon:"reverse",overlay:true},
  {id:"mask",label:"Mask",icon:"mask",overlay:true},
  {id:"link_clip",label:"Link",icon:"link",overlay:true}
]},
{id:"audio",label:"Audio",icon:"music",subs:[
  {id:"voiceover",label:"AI Voice",icon:"mic",overlay:true},
  {id:"upload_aud",label:"Upload",icon:"upload",action:function(){edPickUpload("audio/*","V1")}},
  {id:"volume",label:"Volume",icon:"volume",overlay:true},
  {id:"fade",label:"Fade",icon:"rings",overlay:true},
  {id:"speed",label:"Speed",icon:"clock",overlay:true},
  {id:"timing",label:"Timing",icon:"clock",overlay:true}
]},
{id:"text",label:"Text",icon:"type",subs:[
  {id:"add_text",label:"Add Text",icon:"plus",action:function(){edQuickAddText()}},
  {id:"text_edit",label:"Edit Text",icon:"edit",overlay:true},
  {id:"text_style",label:"Style",icon:"spark",overlay:true},
  {id:"fade",label:"Fade",icon:"rings",overlay:true},
  {id:"transform",label:"Position",icon:"move",overlay:true},
  {id:"timing",label:"Timing",icon:"clock",overlay:true}
]},
{id:"effects",label:"Effects",icon:"spark",subs:[
  {id:"fx_presets",label:"Clip FX",icon:"spark",overlay:true},
  {id:"add_fx_clip",label:"Add FX Track",icon:"plus",action:function(){edAddFxClip("effect","glow","Glow FX")}},
  {id:"ai_frame",label:"AI Frame",icon:"image",overlay:true}
]},
{id:"overlay",label:"Overlay",icon:"layers",subs:[
  {id:"media",label:"Overlay Media",icon:"film",overlay:true},
  {id:"library",label:"Library",icon:"image",overlay:true},
  {id:"upload_ov",label:"Upload Overlay",icon:"upload",action:function(){edUploadTargetTrack="overlay";edPickUpload("video/*,image/*","overlay")}},
  {id:"ai_frame",label:"AI Image",icon:"spark",overlay:true},
  {id:"opacity",label:"Opacity",icon:"eye",overlay:true},
  {id:"fade",label:"Fade",icon:"rings",overlay:true},
  {id:"transform",label:"Transform",icon:"move",overlay:true}
]},
{id:"captions",label:"Captions",icon:"captions",subs:[
  {id:"add_cap",label:"Add Caption",icon:"plus",action:function(){edQuickAddText()}},
  {id:"ai_captions",label:"AI Captions",icon:"spark",overlay:true},
  {id:"transcript",label:"Transcript",icon:"file",overlay:true},
  {id:"text_style",label:"Style",icon:"type",overlay:true}
]},
{id:"filters",label:"Filters",icon:"rings",subs:[
  {id:"filter_presets",label:"Presets",icon:"rings",overlay:true},
  {id:"add_filter_clip",label:"Add Filter",icon:"plus",action:function(){edAddFxClip("filter","warm","Warm Filter")}},
  {id:"adjust_all",label:"Adjust",icon:"sliders",overlay:true}
]},
{id:"adjust",label:"Adjust",icon:"sliders",subs:[
  {id:"adjust_all",label:"Color Sliders",icon:"sliders",overlay:true},
  {id:"opacity",label:"Opacity",icon:"eye",overlay:true},
  {id:"reset_adj",label:"Reset",icon:"regen",action:function(){var c=edEnsureSel();if(!c)return;edPushHist();edAdjResetAll(c);c.fx="none";save();paintStage();renderTimeline();if(edActiveSub)renderToolOverlay();toast("Adjustments reset")}}
]},
{id:"canvas",label:"Canvas",icon:"gauge",subs:[
  {id:"aspect",label:"Aspect Ratio",icon:"film",overlay:true},
  {id:"layers",label:"Layer Order",icon:"layers",overlay:true},
  {id:"transform",label:"Transform",icon:"move",overlay:true},
  {id:"safe",label:"Safe Area",icon:"filter",action:function(){document.getElementById("edSafeBtn").click()}},
  {id:"export",label:"Export Video",icon:"download",action:function(){edExport()}}
]}
];
function findTool(tid){for(var i=0;i<ED_TOOLS.length;i++)if(ED_TOOLS[i].id===tid)return ED_TOOLS[i];return null}
function openToolSub(tid,subId){var aiDef=aiToolDefFor(subId,tid);if(aiDef){edActiveTool=tid;if(pendingAiTool&&pendingAiTool.id===aiDef.id&&pendingAiTool.parent===aiDef.parent){clearPendingAiTool(false);toast(aiDef.label+" removed")}else setPendingAiTool(aiDef);closeToolOverlay();return}edActiveTool=tid;edActiveSub=subId||null;renderBottomBar();if(edActiveSub)renderToolOverlay();else closeToolOverlay()}
function closeToolOverlay(){edActiveSub=null;var ov=document.getElementById("edToolOverlay");if(ov){ov.classList.add("hidden");ov.classList.remove("edSpeedMode");ov.classList.remove("edCropMode");ov.classList.remove("edFxMode");ov.classList.remove("edAdjMode")}try{paintCropGuide()}catch(e){}paintHoldHint();renderBottomBar();renderTrackRail()}
function renderBottomBar(){
var back=document.getElementById("edBarBackBtn"),sc=document.getElementById("edBarScroll");
if(!sc||!back)return;
sc.innerHTML="";
if(!edActiveTool){
back.classList.add("hidden");
ED_TOOLS.forEach(function(t){
var b=document.createElement("button");b.className="edToolBtn";
b.innerHTML=icon(t.icon,18)+"<span>"+esc(t.label)+"</span>";
b.onclick=function(){
  edActiveTool=t.id;
  var toolLaneMap={overlay:"OV",audio:"A1",text:"T1",captions:"T1",effects:"FX",filters:"ADJ"};
  if(toolLaneMap[t.id]){edSetActiveLane(toolLaneMap[t.id],false)}
  else if(t.id==="edit"){
    var vLane=/^V\d+$/.test(edActiveLane)?edActiveLane:"V1";
    edSetActiveLane(vLane,false);
  }
  renderBottomBar();renderTrackRail();
};
sc.appendChild(b);
});
}else{
back.classList.remove("hidden");
var tool=findTool(edActiveTool);
if(!tool){edActiveTool=null;renderBottomBar();return}
tool.subs.forEach(function(s){
var b=document.createElement("button");
b.className="edToolBtn"+(edActiveSub===s.id?" active":"")+(s.danger?" danger":"");
b.innerHTML=icon(s.icon,17)+"<span>"+esc(s.label)+"</span>";
b.onclick=function(){
if(s.action){s.action();return}
var aiDef=aiToolDefFor(s.id,edActiveTool,s.label,s.icon);if(aiDef){if(pendingAiTool&&pendingAiTool.id===aiDef.id&&pendingAiTool.parent===aiDef.parent){clearPendingAiTool(false);toast(aiDef.label+" removed")}else setPendingAiTool(aiDef);closeToolOverlay();return}
if(s.id==="media"){
  if(edActiveTool==="overlay")edUploadTargetTrack="overlay";
  else if(edActiveTool==="edit"&&edUploadTargetTrack==="overlay")edUploadTargetTrack=/^V\d+$/.test(edActiveLane)?edActiveLane:"V1";
}
if(edActiveSub===s.id){closeToolOverlay()}else{edActiveSub=s.id;renderBottomBar();renderToolOverlay()}
};
sc.appendChild(b);
});
}
}
function edPickUpload(accept,track){edUploadTargetTrack=track||"V1";var f=document.getElementById("edFileInputEl");if(!f)return;f.accept=accept||"video/*,image/*,audio/*";f.value="";f.click()}
function edQuickAddText(){var E=ed();var c={id:uid(),kind:"text",src:"",name:"caption",start:edPlay.t,dur:3,text:"New caption",x:50,y:78,scale:100,fontSize:30,color:"#ffffff"};E.clips.push(normLayer(c));edPushHist();E.sel=c.id;edActiveLane="T1";active().updated=now();save();renderEditor();openToolSub("text","text_edit");toast("Text added")}
function edAddFxClip(kind,fx,name){var E=ed();var c={id:uid(),kind:kind,src:"",name:name||fx,start:edPlay.t,dur:3,fx:fx||"none",x:50,y:50,scale:100};E.clips.push(normLayer(c));edPushHist();E.sel=c.id;edActiveLane=kind==="filter"?"ADJ":"FX";active().updated=now();save();renderEditor();openToolSub(kind==="filter"?"filters":"effects",kind==="filter"?"filter_presets":"fx_presets");toast((name||kind)+" added")}
function makeSlider(label,val,min,max,step,unit,onInput){
var w=document.createElement("div");w.className="edSliderRow";
var top=document.createElement("div");top.className="edSliderTop";
var sp=document.createElement("span");sp.textContent=label;
var b=document.createElement("b");b.textContent=val+(unit||"");
top.appendChild(sp);top.appendChild(b);w.appendChild(top);
var r=document.createElement("input");r.type="range";r.min=min;r.max=max;r.step=step||1;r.value=val;
r.oninput=function(){var v=+r.value;b.textContent=v+(unit||"");onInput(v)};
r.onchange=function(){edPushHist();save()};
w.appendChild(r);return w;
}
function makeNum(label,val,step,min,cb){
var d=document.createElement("div");d.className="field";d.style.marginBottom="0";
var l=document.createElement("label");l.textContent=label;d.appendChild(l);
var i=document.createElement("input");i.className="inp";i.type="number";i.step=step||1;if(min!=null)i.min=min;i.value=val;
i.onchange=function(){edPushHist();cb(+i.value||0)};
d.appendChild(i);return d;
}
var ED_FX_LIST_V2=[
{k:"none",label:"None",cats:["Trending","Black Friday","Classic","NEW","Hits","Party","Motion","3D","Light","Edits"],g:""},
{k:"camfocus",label:"Camera Focus",cats:["Trending","Classic"],g:"linear-gradient(135deg,#7dd3fc,#1e3a8a)"},
{k:"videocam",label:"Video Cam",cats:["Trending","Hits","Black Friday"],g:"linear-gradient(135deg,#f59e0b,#dc2626)"},
{k:"minizoom",label:"Mini Zoom",cats:["Trending","Motion"],g:"linear-gradient(135deg,#fda4af,#be185d)"},
{k:"onoff",label:"On & Off",cats:["Trending","Party"],g:"linear-gradient(135deg,#38bdf8,#6366f1)"},
{k:"kinetic",label:"Kinetic Shots",cats:["Trending","Hits"],g:"linear-gradient(135deg,#a5b4fc,#312e81)"},
{k:"highlight",label:"Highlight",cats:["Light","Edits"],g:"linear-gradient(135deg,#fef3c7,#f59e0b)"},
{k:"camerashake",label:"Camera Shake",cats:["Trending","Motion"],g:"linear-gradient(135deg,#94a3b8,#334155)"},
{k:"rollfilm",label:"Rolling Film",cats:["Classic","Trending"],g:"linear-gradient(135deg,#d6b48c,#7c5a36)"},
{k:"oldtv",label:"Old TV",cats:["Classic"],g:"linear-gradient(135deg,#6b7280,#111827)"},
{k:"zoomlens",label:"Zoom Lens",cats:["Motion","Trending"],g:"linear-gradient(135deg,#67e8f9,#0369a1)"},
{k:"slowzooms",label:"Slow Zooms",cats:["Motion","Light"],g:"linear-gradient(135deg,#bae6fd,#1d4ed8)"},
{k:"leak",label:"Leak 2",cats:["Light","Party","NEW"],g:"linear-gradient(135deg,#fdba74,#ea580c)"},
{k:"grim",label:"Grim Neo",cats:["Hits","NEW"],g:"linear-gradient(135deg,#374151,#030712)"},
{k:"noir",label:"Noir",cats:["Classic","Trending"],g:"linear-gradient(135deg,#000,#6b7280)"},
{k:"sharpen",label:"Smart Sharpen",cats:["Edits","Hits"],g:"linear-gradient(135deg,#e0f2fe,#0284c7)"},
{k:"vintage",label:"Retro Cinema",cats:["Classic","Trending"],g:"linear-gradient(135deg,#d97706,#78350f)"},
{k:"beatzoom",label:"Beat Zoom",cats:["Motion","Party","Black Friday"],g:"linear-gradient(135deg,#f472b6,#9d174d)"},
{k:"tunnelzoom",label:"Tunnel Zoom",cats:["Motion","3D","NEW"],g:"linear-gradient(135deg,#312e81,#000)"},
{k:"motionbg",label:"Motion BG",cats:["Motion"],g:"linear-gradient(135deg,#64748b,#0f172a)"},
{k:"wobblyflash",label:"Wobbly Flash",cats:["Party","Light"],g:"linear-gradient(135deg,#fef9c3,#eab308)"},
{k:"flashshake",label:"Flash Shake",cats:["Party","Motion"],g:"linear-gradient(135deg,#fde68a,#b45309)"},
{k:"shake",label:"Shake",cats:["Party","Motion"],g:"linear-gradient(135deg,#cbd5e1,#475569)"},
{k:"fade",label:"Fade",cats:["Light","Classic"],g:"linear-gradient(135deg,#94a3b8,#f1f5f9)"},
{k:"grain",label:"Grainy Crackle",cats:["Classic"],g:"linear-gradient(135deg,#78716c,#292524)"},
{k:"chromatic",label:"Chromatic",cats:["Edits","3D"],g:"linear-gradient(135deg,#22d3ee,#a855f7)"},
{k:"slamzoom",label:"Slam Zoom",cats:["Motion","Hits"],g:"linear-gradient(135deg,#f43f5e,#881337)"},
{k:"pop",label:"Pop",cats:["Party","Hits","Black Friday"],g:"linear-gradient(135deg,#f59e0b,#ef4444)"},
{k:"warm",label:"Warm",cats:["Light","Trending"],g:"linear-gradient(135deg,#fde68a,#b45309)"},
{k:"cool",label:"Cool",cats:["Light"],g:"linear-gradient(135deg,#7dd3fc,#1e3a8a)"},
{k:"glow",label:"Glow",cats:["Light","Party","Black Friday"],g:"linear-gradient(135deg,#67e8f9,#c4b5fd)"},
{k:"blur",label:"Blur",cats:["Light"],g:"linear-gradient(135deg,#334155,#a5b4fc)"},
{k:"cinematic",label:"Cinematic",cats:["Classic","Trending"],g:"linear-gradient(135deg,#1e293b,#0f766e)"},
{k:"vivid",label:"Vivid",cats:["Edits","Party"],g:"linear-gradient(135deg,#4ade80,#166534)"},
{k:"glitch",label:"Glitch",cats:["3D","Edits"],g:"linear-gradient(135deg,#22d3ee,#e879f9)"},
{k:"disco",label:"Disco",cats:["Party","NEW"],g:"linear-gradient(135deg,#f0abfc,#7c3aed)"},
{k:"partyflash",label:"Party Flash",cats:["Party","Light"],g:"linear-gradient(135deg,#fde047,#db2777)"}
];
var ED_FILTER_LIST_V2=[
{k:"none",label:"None",cats:["Trending","Black Friday","Classic","NEW","Hits","Party","Light","Edits"],g:""},
{k:"cinematic",label:"Cinematic",cats:["Trending","Classic"],g:"linear-gradient(135deg,#1e293b,#0f766e)"},
{k:"warm",label:"Warm",cats:["Light","Trending"],g:"linear-gradient(135deg,#fde68a,#b45309)"},
{k:"cool",label:"Cool",cats:["Light"],g:"linear-gradient(135deg,#7dd3fc,#1e3a8a)"},
{k:"pop",label:"Pop",cats:["Party","Hits","Black Friday"],g:"linear-gradient(135deg,#f59e0b,#ef4444)"},
{k:"vivid",label:"Vivid",cats:["Edits","Party"],g:"linear-gradient(135deg,#4ade80,#166534)"},
{k:"noir",label:"Noir",cats:["Classic","Trending"],g:"linear-gradient(135deg,#000,#6b7280)"},
{k:"vintage",label:"Vintage",cats:["Classic"],g:"linear-gradient(135deg,#d97706,#78350f)"},
{k:"fade",label:"Fade",cats:["Light","Classic"],g:"linear-gradient(135deg,#94a3b8,#f1f5f9)"},
{k:"leak",label:"Leak",cats:["Light","Party","NEW"],g:"linear-gradient(135deg,#fdba74,#ea580c)"},
{k:"grim",label:"Grim",cats:["Hits","NEW"],g:"linear-gradient(135deg,#374151,#030712)"},
{k:"highlight",label:"Highlight",cats:["Light","Edits"],g:"linear-gradient(135deg,#fef3c7,#f59e0b)"},
{k:"camfocus",label:"Soft Focus",cats:["Light","Classic"],g:"linear-gradient(135deg,#7dd3fc,#1e3a8a)"}
];
function edCapFxGrid(body,c,items,isFilter){
  var FX_TABS=isFilter?["Trending","Black Friday","Classic","NEW","Hits","Party","Light","Edits"]:["Trending","Black Friday","Classic","NEW","Hits","Party","Motion","3D","Light","Edits"];
  var wrap=document.createElement("div");wrap.className="edFxPanel";
  var curTab="Trending",curQ="";
  var sRow=document.createElement("div");sRow.className="edFxSearchRow";
  var sBox=document.createElement("div");sBox.className="edFxSearchBox";
  sBox.innerHTML='<svg class="ic" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></svg>';
  var sInp=document.createElement("input");sInp.type="text";sInp.placeholder=isFilter?"Search filters":"Search effects";sInp.setAttribute("aria-label",sInp.placeholder);
  sBox.appendChild(sInp);sRow.appendChild(sBox);
  var done=document.createElement("button");done.type="button";done.className="edFxDone";done.title="Done";done.innerHTML=icon("check",19);
  done.onclick=function(){save();closeToolOverlay()};
  sRow.appendChild(done);wrap.appendChild(sRow);
  var tabsEl=document.createElement("div");tabsEl.className="edFxTabs";wrap.appendChild(tabsEl);
  var grid=document.createElement("div");grid.className="edFxGrid";wrap.appendChild(grid);
  var sheet=document.createElement("div");sheet.className="edFxSheet";wrap.appendChild(sheet);
  var sHead=document.createElement("div");sHead.className="edFxSheetHead";
  var sReset=document.createElement("button");sReset.type="button";sReset.className="edFxSheetBtn";sReset.innerHTML=icon("regen",13)+"<span>Reset</span>";
  var sTitle=document.createElement("span");sTitle.className="edFxSheetTitle";
  var sClose=document.createElement("button");sClose.type="button";sClose.className="edFxSheetBtn";sClose.title="Close adjust";sClose.innerHTML=icon("check",15);
  sClose.onclick=function(){sheet.classList.remove("show")};
  sHead.appendChild(sReset);sHead.appendChild(sTitle);sHead.appendChild(sClose);sheet.appendChild(sHead);
  function mkSlider(lbl,min,max,step,key,fmt){
    var row=document.createElement("div");row.className="edFxSlRow";
    var l=document.createElement("span");l.className="edFxSlLbl";l.textContent=lbl;
    var inp=document.createElement("input");inp.type="range";inp.className="edFxRange";inp.min=min;inp.max=max;inp.step=step;inp.setAttribute("aria-label",lbl);
    var v=document.createElement("span");v.className="edFxSlVal";
    row.appendChild(l);row.appendChild(inp);row.appendChild(v);sheet.appendChild(row);
    var pushed=false;
    var sync=function(){var val=key==="fxSpeed"?(c.fxSpeed==null?1:+c.fxSpeed):(c.fxRange==null?100:+c.fxRange);inp.value=val;var p=((+val-min)/(max-min))*100;inp.style.background="linear-gradient(90deg,#14b8a6 "+p+"%,var(--edFxRangeRest,#3d3d3d) "+p+"%)";v.textContent=fmt(+val)};
    inp.addEventListener("pointerdown",function(){if(!pushed){edPushHist();pushed=true}});
    inp.addEventListener("input",function(){if(!pushed){edPushHist();pushed=true}c[key]=+inp.value;save();paintStage();sync()});
    inp.addEventListener("change",function(){pushed=false;save()});
    return {sync:function(){pushed=false;sync()},row:row};
  }
  var slSpeed=mkSlider("Speed",0,2,0.05,"fxSpeed",function(v){return (Math.round(v*100)/100)+"x"});
  var slRange=mkSlider("Range",0,100,1,"fxRange",function(v){return Math.round(v)+"%"});
  if(isFilter)slSpeed.row.style.display="none";
  sReset.onclick=function(){edPushHist();c.fxSpeed=1;c.fxRange=100;save();paintStage();slSpeed.sync();slRange.sync()};
  function normKey(k){return k==="bw"?"noir":k}
  function openSheet(){
    var it=null;for(var ii=0;ii<items.length;ii++){if(items[ii].k===normKey(c.fx||"none")){it=items[ii];break}}
    sTitle.textContent=it?it.label:"Adjust";
    slSpeed.sync();slRange.sync();sheet.classList.add("show");
  }
  function paint(){
    var keepScroll=grid.scrollTop||0;
    tabsEl.innerHTML="";
    FX_TABS.forEach(function(t){var b=document.createElement("button");b.type="button";b.className="edFxTab"+(curTab===t?" on":"");b.textContent=t;b.onclick=function(){curTab=t;paint()};tabsEl.appendChild(b)});
    grid.innerHTML="";
    var shown=0;
    items.forEach(function(it){
      if(it.cats&&it.cats.indexOf(curTab)<0)return;
      if(curQ&&it.label.toLowerCase().indexOf(curQ)<0)return;
      shown++;
      var isOn=normKey(c.fx||"none")===it.k;
      var tile=document.createElement("button");tile.type="button";tile.className="edFxTile"+(isOn?" on":"");
      var th=document.createElement("div");th.className="edFxThumb";
      if(it.k==="none"){var ng=document.createElement("span");ng.className="edFxNoneGlyph";ng.textContent="⊘";th.appendChild(ng)}
      else{
        var bg=document.createElement("div");bg.className="bg";bg.style.background=it.g;
        var bf=ED_FX[it.k];if(bf)bg.style.filter=bf;
        th.appendChild(bg);
        var ht=document.createElement("span");ht.className="edFxHeart";ht.textContent="♥";th.appendChild(ht);
      }
      if(isOn&&it.k!=="none"){
        var ab=document.createElement("span");ab.className="edFxAdjBtn";ab.innerHTML=icon("sliders",14)+"<span>Adjust</span>";
        ab.addEventListener("click",function(e){e.stopPropagation();openSheet()});
        th.appendChild(ab);
      }
      var lb=document.createElement("span");lb.className="edFxTileLbl";lb.textContent=it.label;
      tile.appendChild(th);tile.appendChild(lb);
      tile.onclick=function(){if(normKey(c.fx||"none")!==it.k){edPushHist();c.fx=it.k;save();paintStage();renderTimeline()}paint()};
      grid.appendChild(tile);
    });
    if(!shown){var em=document.createElement("div");em.className="edFxEmpty";em.textContent="No matches";grid.appendChild(em)}
    grid.scrollTop=keepScroll;
  }
  sInp.addEventListener("input",function(){curQ=sInp.value.toLowerCase().trim();paint()});
  body.appendChild(wrap);paint();
}
/* Crop stage guide: thirds grid + corner/edge handles over the selected clip's
   kept region in the preview. Lives in #edStageWrap (sibling of the stage, so
   buildStage rebuilds never wipe it). Insets are % of the layer box, matching
   the clip-path applied to the media element in paintStage. */
var edCropGuideEl=null,edCropDrag=null,edCropScrubRefs=null;
var edAdjTab="position";
var edColorParam="brightness";
var edColorMode="customize";
var ED_ADJ_PARAMS=[
{id:"brightness",label:"Brightness",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"4\"/><path d=\"M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4\"/>"},
{id:"contrast",label:"Contrast",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M12 4a8 8 0 0 1 0 16z\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"saturation",label:"Saturation",min:-100,max:100,svg:"<path d=\"M12 3s6 6.6 6 11a6 6 0 0 1-12 0c0-4.4 6-11 6-11z\"/>"},
{id:"brilliance",label:"Brilliance",min:-100,max:100,svg:"<circle cx=\"11\" cy=\"13\" r=\"3.2\"/><path d=\"M11 4v2M11 20v2M3 13h2M17 13h2M5.5 7.5l1.4 1.4M15.1 17.1l1.4 1.4M18.5 7.5l-1.4 1.4\"/><path d=\"M18.6 2.6l.7 1.9 1.9.7-1.9.7-.7 1.9-.7-1.9-1.9-.7 1.9-.7z\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"sharpen",label:"Sharpen",min:-100,max:100,svg:"<path d=\"M12 5 20 19H4z\"/><path d=\"M12 10.5v4.5\"/>"},
{id:"clarity",label:"Clarity",min:-100,max:100,tag:"Free",svg:"<path d=\"M3 19 9 7l4 6 3-4 5 10z\"/><path d=\"m9 7 1.4 2.1\"/>"},
{id:"hsl",label:"HSL",min:-100,max:100,text:"HSL"},
{id:"graphs",label:"Graphs",min:-100,max:100,svg:"<path d=\"M5 3v18M5 21h16\"/><path d=\"M5 17c3-1 4-8 7-8s4 6 7 3\"/>"},
{id:"highlights",label:"Highlights",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M4 12a8 8 0 0 0 16 0z\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"shadows",label:"Shadows",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M4 12a8 8 0 0 1 16 0z\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"whites",label:"Whites",min:-100,max:100,svg:"<rect x=\"4\" y=\"4\" width=\"16\" height=\"16\" rx=\"2\"/><path d=\"M8 16v-5M12 16V7M16 16v-8\"/>"},
{id:"blacks",label:"Blacks",min:-100,max:100,svg:"<rect x=\"4\" y=\"4\" width=\"16\" height=\"16\" rx=\"2\"/><path d=\"M8 16v-9M12 16v-6M16 16v-3\"/>"},
{id:"temp",label:"Temp",min:-100,max:100,svg:"<path d=\"M14 13.6V5a2 2 0 0 0-4 0v8.6a4.5 4.5 0 1 0 4 0z\"/><circle cx=\"12\" cy=\"17.6\" r=\"1.4\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"hue",label:"Hue",min:-180,max:180,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M4 12h16M12 4c2.5 2.2 3.8 5 3.8 8s-1.3 5.8-3.8 8c-2.5-2.2-3.8-5-3.8-8S9.5 6.2 12 4z\"/>"},
{id:"fade",label:"Fade",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M4 12h16\"/><path d=\"M4 12a8 8 0 0 1 16 0z\" fill=\"currentColor\" stroke=\"none\" fill-opacity=\".3\"/>"},
{id:"vignette",label:"Vignette",min:-100,max:100,svg:"<rect x=\"3.5\" y=\"4.5\" width=\"17\" height=\"15\" rx=\"3\"/><rect x=\"8\" y=\"8.5\" width=\"8\" height=\"7\" rx=\"1.5\"/><circle cx=\"12\" cy=\"12\" r=\"1.1\" fill=\"currentColor\" stroke=\"none\"/>"},
{id:"grain",label:"Grain",min:-100,max:100,svg:"<circle cx=\"12\" cy=\"12\" r=\"8\"/><circle cx=\"9\" cy=\"9\" r=\"1\" fill=\"currentColor\" stroke=\"none\"/><circle cx=\"15\" cy=\"10\" r=\"1\" fill=\"currentColor\" stroke=\"none\"/><circle cx=\"10\" cy=\"14\" r=\"1\" fill=\"currentColor\" stroke=\"none\"/><circle cx=\"14\" cy=\"15\" r=\"1\" fill=\"currentColor\" stroke=\"none\"/>"}
];
function edAdjParamDef(id){for(var i=0;i<ED_ADJ_PARAMS.length;i++)if(ED_ADJ_PARAMS[i].id===id)return ED_ADJ_PARAMS[i];return ED_ADJ_PARAMS[0]}
function edAdjGet(c,id){
  if(!c)return 0;
  if(id==="brightness")return Math.max(-100,Math.min(100,(c.brightness==null?100:+c.brightness)-100));
  if(id==="contrast")return Math.max(-100,Math.min(100,(c.contrast==null?100:+c.contrast)-100));
  if(id==="saturation")return Math.max(-100,Math.min(100,(c.saturate==null?100:+c.saturate)-100));
  if(id==="hue")return +c.hueAdj||0;
  if(id==="fade")return +c.fadeAdj||0;
  if(id==="grain")return +c.grainAdj||0;
  if(id==="hsl")return +c.hslH||0;
  return Math.max(-100,Math.min(100,+c[id]||0));
}
function edAdjSet(c,id,v){
  if(id==="brightness")c.brightness=100+v;
  else if(id==="contrast")c.contrast=100+v;
  else if(id==="saturation")c.saturate=100+v;
  else if(id==="hue")c.hueAdj=v;
  else if(id==="fade")c.fadeAdj=v;
  else if(id==="grain")c.grainAdj=v;
  else if(id!=="hsl")c[id]=v;
}
var ED_ADJ_FIELDS=["brightness","contrast","saturate","blur","brilliance","sharpen","clarity","graphs","highlights","shadows","whites","blacks","temp","hueAdj","fadeAdj","vignette","grainAdj","hslH","hslS","hslL"];
function edAdjResetAll(c){if(!c)return;c.brightness=100;c.contrast=100;c.saturate=100;c.blur=0;ED_ADJ_FIELDS.slice(4).forEach(function(f){c[f]=0})}
function edAdjCopyToAll(src){if(!src)return 0;var n=0;edLayers().forEach(function(x){if(x.id===src.id||x.kind==="audio")return;ED_ADJ_FIELDS.forEach(function(f){x[f]=src[f]});n++});return n}
function edAdjParamModified(c,p){if(!c)return false;if(p.id==="hsl")return (+c.hslH||0)!==0||(+c.hslS||0)!==0||(+c.hslL||0)!==0;return edAdjGet(c,p.id)!==0}
function edAdjMakeSlider(opts){
  var row=document.createElement("div");row.className="edAdjSliderRow";
  if(opts.label){var lbl=document.createElement("span");lbl.className="edAdjSliderLbl";lbl.textContent=opts.label;row.appendChild(lbl)}
  var track=document.createElement("div");track.className="edAdjSliderTrack";track.tabIndex=0;track.setAttribute("role","slider");
  var ctr=document.createElement("span");ctr.className="edAdjSliderCenter";track.appendChild(ctr);
  var hdl=document.createElement("span");hdl.className="edAdjSliderHandle";track.appendChild(hdl);
  row.appendChild(track);
  var val=document.createElement("span");val.className="edAdjSliderVal";row.appendChild(val);
  function paint(){var v=opts.get();var fr=(v-opts.min)/(opts.max-opts.min);hdl.style.left=(Math.max(0,Math.min(1,fr))*100)+"%";val.textContent=opts.fmt?opts.fmt(v):String(Math.round(v));track.setAttribute("aria-valuenow",String(Math.round(v)))}
  var dragging=false,pushed=false;
  function apply(v){v=Math.max(opts.min,Math.min(opts.max,Math.round(v)));opts.set(v);paintStage();paint();if(opts.onMod)opts.onMod()}
  function fromEvent(e){var r=track.getBoundingClientRect();if(!r.width)return opts.get();var fr=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));return opts.min+fr*(opts.max-opts.min)}
  function pushOnce(){if(!pushed){edPushHist();pushed=true}}
  track.addEventListener("pointerdown",function(e){e.preventDefault();dragging=true;pushOnce();try{track.setPointerCapture(e.pointerId)}catch(err){}apply(fromEvent(e))});
  track.addEventListener("pointermove",function(e){if(dragging)apply(fromEvent(e))});
  function up(){if(dragging){dragging=false;save()}}
  track.addEventListener("pointerup",up);track.addEventListener("pointercancel",up);
  track.addEventListener("dblclick",function(){pushOnce();apply(0);save()});
  track.addEventListener("keydown",function(e){var d=0,stp=e.shiftKey?10:1;if(e.key==="ArrowLeft"||e.key==="ArrowDown")d=-stp;else if(e.key==="ArrowRight"||e.key==="ArrowUp")d=stp;else if(e.key==="Home"){e.preventDefault();pushOnce();apply(opts.min);save();return}else return;e.preventDefault();pushOnce();apply(opts.get()+d);save()});
  opts.parent.appendChild(row);paint();
  return{paint:paint,row:row,track:track};
}
function cropKindOk(c){return !!c&&["video","image","overlay"].indexOf(c.kind)>=0}
function cropGuideGeom(c){
  var st=document.getElementById("edStage"),wrap=document.getElementById("edStageWrap");
  if(!st||!wrap||!c)return null;
  var sr=st.getBoundingClientRect(),wr=wrap.getBoundingClientRect();
  if(!(sr.width>10&&sr.height>10))return null;
  var sc=(+c.scale||100)/100;
  return {visW:sr.width*sc,visH:sr.height*sc,cx:(sr.left-wr.left)+(+c.x||50)/100*sr.width,cy:(sr.top-wr.top)+(+c.y||50)/100*sr.height};
}
function ensureCropGuideEl(){
  if(edCropGuideEl)return edCropGuideEl;
  var g=document.createElement("div");g.id="edCropGuide";g.hidden=true;
  [33.333,66.666].forEach(function(p){
    var v=document.createElement("i");v.className="gGridV";v.style.left=p+"%";g.appendChild(v);
    var h=document.createElement("i");h.className="gGridH";h.style.top=p+"%";g.appendChild(h);
  });
  var mv=document.createElement("div");mv.className="gMove";mv.dataset.h="move";g.appendChild(mv);
  [["nw","c-nw"],["n","e-n"],["ne","c-ne"],["e","e-e"],["se","c-se"],["s","e-s"],["sw","c-sw"],["w","e-w"]].forEach(function(pr){
    var hd=document.createElement("div");hd.className="gHdl "+pr[1];hd.dataset.h=pr[0];
    hd.innerHTML=(pr[1].indexOf("c-")===0)?'<i class="h"></i><i class="v"></i>':"<i></i>";
    g.appendChild(hd);
  });
  g.addEventListener("pointerdown",cropGuideDown);
  edCropGuideEl=g;return g;
}
function removeCropGuideEl(){if(edCropGuideEl&&edCropGuideEl.parentNode)edCropGuideEl.parentNode.removeChild(edCropGuideEl);if(edCropGuideEl)edCropGuideEl.hidden=true}
function paintCropGuide(){
  try{
    if(edActiveSub!=="crop"){removeCropGuideEl();return}
    var c=edSel();
    if(!cropKindOk(c)){if(edCropGuideEl)edCropGuideEl.hidden=true;return}
    var geo=cropGuideGeom(c);if(!geo){if(edCropGuideEl)edCropGuideEl.hidden=true;return}
    var g=ensureCropGuideEl(),wrap=document.getElementById("edStageWrap");
    if(!wrap)return;
    if(g.parentNode!==wrap)wrap.appendChild(g);
    var L=+c.cropL||0,T=+c.cropT||0,R=+c.cropR||0,B=+c.cropB||0;
    g.hidden=false;
    g.style.left=(geo.cx-geo.visW/2+geo.visW*L/100)+"px";
    g.style.top=(geo.cy-geo.visH/2+geo.visH*T/100)+"px";
    g.style.width=Math.max(12,geo.visW*(100-L-R)/100)+"px";
    g.style.height=Math.max(12,geo.visH*(100-T-B)/100)+"px";
    if(edCropScrubRefs&&edCropScrubRefs.handle&&document.contains(edCropScrubRefs.handle)){
      var dur=Math.max(0.2,+c.dur||0.2),lt=Math.max(0,Math.min(dur,(+edPlay.t||0)-(+c.start||0))),fr=dur?lt/dur:0;
      edCropScrubRefs.handle.style.left=(fr*100)+"%";
      if(edCropScrubRefs.fill)edCropScrubRefs.fill.style.width=(fr*100)+"%";
      var t0=fmtMS(lt),t1=fmtMS(dur);
      if(edCropScrubRefs.t0&&edCropScrubRefs.t0.textContent!==t0)edCropScrubRefs.t0.textContent=t0;
      if(edCropScrubRefs.t1&&edCropScrubRefs.t1.textContent!==t1)edCropScrubRefs.t1.textContent=t1;
    }
  }catch(e){}
}
function cropGuideDown(e){
  var hd=(e.target&&e.target.closest)?e.target.closest("[data-h]"):null;
  if(!hd)return;
  var c=edSel();if(!cropKindOk(c))return;
  var geo=cropGuideGeom(c);if(!geo)return;
  e.preventDefault();e.stopPropagation();
  edCropDrag={h:hd.dataset.h,x0:e.clientX,y0:e.clientY,L:+c.cropL||0,T:+c.cropT||0,R:+c.cropR||0,B:+c.cropB||0,visW:geo.visW,visH:geo.visH,pushed:false};
  try{edCropGuideEl.setPointerCapture(e.pointerId)}catch(err){}
  var mv=function(ev){
    var d=edCropDrag;if(!d)return;
    var cc=edSel();if(!cc)return;
    var dxp=(ev.clientX-d.x0)/Math.max(20,d.visW)*100,dyp=(ev.clientY-d.y0)/Math.max(20,d.visH)*100;
    var MIN=8,q=function(v){return Math.round(Math.max(0,v)*10)/10};
    if(d.h==="move"){
      var shx=Math.max(-d.L,Math.min(d.R,dxp)),shy=Math.max(-d.T,Math.min(d.B,dyp));
      cc.cropL=q(d.L+shx);cc.cropR=q(d.R-shx);cc.cropT=q(d.T+shy);cc.cropB=q(d.B-shy);
    }else{
      if(d.h.indexOf("w")>=0)cc.cropL=q(d.L+dxp);
      if(d.h.indexOf("e")>=0)cc.cropR=q(d.R-dxp);
      if(d.h==="n"||d.h==="ne"||d.h==="nw")cc.cropT=q(d.T+dyp);
      if(d.h==="s"||d.h==="se"||d.h==="sw")cc.cropB=q(d.B-dyp);
      if((+cc.cropL||0)+(+cc.cropR||0)>100-MIN){if(d.h.indexOf("w")>=0)cc.cropL=Math.max(0,Math.round((100-MIN-(+cc.cropR||0))*10)/10);else cc.cropR=Math.max(0,Math.round((100-MIN-(+cc.cropL||0))*10)/10)}
      if((+cc.cropT||0)+(+cc.cropB||0)>100-MIN){if(d.h==="n"||d.h==="ne"||d.h==="nw")cc.cropT=Math.max(0,Math.round((100-MIN-(+cc.cropB||0))*10)/10);else cc.cropB=Math.max(0,Math.round((100-MIN-(+cc.cropT||0))*10)/10)}
    }
    cc.cropAspect="custom";
    if(!d.pushed){edPushHist();d.pushed=true}
    paintStage();
  };
  var up=function(){
    window.removeEventListener("pointermove",mv);window.removeEventListener("pointerup",up);window.removeEventListener("pointercancel",up);
    var was=edCropDrag;edCropDrag=null;
    if(was&&was.pushed){save();if(edActiveSub)renderToolOverlay()}
  };
  window.addEventListener("pointermove",mv);window.addEventListener("pointerup",up);window.addEventListener("pointercancel",up);
}
function renderToolOverlay(){
var ov=document.getElementById("edToolOverlay"),body=document.getElementById("edToolOverlayBody"),titleEl=document.getElementById("edOverlayTitleEl"),pill=document.getElementById("edOverlayLayerEl");
if(!ov||!body)return;
if(!edActiveSub){ov.classList.add("hidden");return}
ov.classList.remove("hidden");ov.classList.toggle("edSpeedMode",edActiveSub==="speed");ov.classList.toggle("edCropMode",edActiveSub==="crop");ov.classList.toggle("edFxMode",edActiveSub==="fx_presets"||edActiveSub==="filter_presets"||edActiveSub==="adjust_all");ov.classList.toggle("edAdjMode",edActiveSub==="transform");if(edActiveSub!=="crop")paintCropGuide();paintHoldHint();body.innerHTML="";
var p=active();if(!p)return;
var tool=findTool(edActiveTool);
var subObj=null;if(tool)tool.subs.forEach(function(s){if(s.id===edActiveSub)subObj=s});
if(titleEl)titleEl.textContent=(tool?tool.label+" · ":"")+(subObj?subObj.label:edActiveSub);
var c=edSel();
if(pill){if(c){pill.classList.remove("hidden");pill.textContent=c.name||c.kind}else pill.classList.add("hidden")}
var needLayer=["timing","transform","speed","fade","volume","opacity","text_edit","text_style","fx_presets","filter_presets","adjust_all","animation","crop","replace","quality","freeze","reverse","mask","link_clip"];
if(needLayer.indexOf(edActiveSub)>=0&&!c){c=edEnsureSel();if(pill&&c){pill.classList.remove("hidden");pill.textContent=c.name||c.kind}}
if(edActiveSub==="aspect"){
  var arRow=document.createElement("div");arRow.className="edChipRow";
  Object.keys(ED_ASPECTS).forEach(function(k){
    var b=document.createElement("button");b.className="edPresetChip"+(edAspect()===k?" active":"");
    b.textContent=ED_ASPECTS[k].label;
    b.onclick=function(){ed().aspect=k;save();sizeStage();paintStage();renderToolOverlay();toast("Canvas "+k)};
    arRow.appendChild(b);
  });
  body.appendChild(arRow);return;
}
if(edActiveSub==="media"){
  var topR=document.createElement("div");topR.style.cssText="display:flex;gap:8px;align-items:center;margin-bottom:8px;flex-wrap:wrap";
  var upB=document.createElement("button");upB.className="btn btn-primary btn-sm";upB.innerHTML=icon("upload",14)+"<span>Upload Media</span>";
  upB.onclick=function(){edPickUpload("video/*,image/*,audio/*",edUploadTargetTrack||"V1")};topR.appendChild(upB);
  var trkBar=document.createElement("div");trkBar.className="edChipRow";trkBar.style.gap="5px";
  var vt=edVideoTracks();
  vt.forEach(function(tid){
    var tb=document.createElement("button");
    tb.className="edPresetChip"+(edUploadTargetTrack===tid?" active":"");
    tb.style.padding="4px 9px";tb.style.fontSize="11px";
    tb.textContent=tid==="V1"?"Cover (V1)":"Video "+tid.slice(1);
    tb.onclick=function(){edUploadTargetTrack=tid;edActiveLane=tid;renderToolOverlay();renderTimeline()};
    trkBar.appendChild(tb);
  });
  var ovB=document.createElement("button");
  ovB.className="edPresetChip"+(edUploadTargetTrack==="overlay"?" active":"");
  ovB.style.padding="4px 9px";ovB.style.fontSize="11px";ovB.textContent="Overlay";
  ovB.onclick=function(){edUploadTargetTrack="overlay";edActiveLane="OV";renderToolOverlay();renderTimeline()};
  trkBar.appendChild(ovB);
  var addV=document.createElement("button");
  addV.className="edPresetChip";addV.style.padding="4px 9px";addV.style.fontSize="11px";addV.textContent="+ Video Layer";
  addV.onclick=function(){edAddVideoTrack();renderToolOverlay()};
  trkBar.appendChild(addV);
  topR.appendChild(trkBar);
  body.appendChild(topR);
  if(!(p.media||[]).length){var em=document.createElement("div");em.className="empty";em.style.padding="18px";em.textContent="No media yet — upload video, image, or audio, or stage files in Chat.";body.appendChild(em);return}
  var g=document.createElement("div");g.className="edMediaGrid";
  (p.media||[]).forEach(function(m){
    var card=document.createElement("button");card.className="edMediaCard";
    var th=document.createElement("div");th.className="edMediaCardThumb";
    var thUrl=mediaThumb(m);
    if(thUrl){var im=document.createElement("img");im.src=thUrl;im.draggable=false;th.appendChild(im)}
    else{th.innerHTML=icon(m.kind==="audio"?"music":m.kind==="link"?"play":m.kind==="video"?"film":"file",22)}
    card.appendChild(th);
    var ft=document.createElement("div");ft.className="edMediaCardFoot";ft.textContent=(m.name||m.kind)+(m.size>1048576?" · "+fmtBytes(m.size):"");card.appendChild(ft);
    card.onclick=function(){addLayerFromMedia(m.id,{x:50,y:50,start:edPlay.t,track:(m.kind==="image"||m.kind==="video")?(edUploadTargetTrack||"V1"):undefined})};
    g.appendChild(card);
  });
  body.appendChild(g);return;
}
if(edActiveSub==="library"){
var lg=document.createElement("div");lg.className="edLibGrid";
edLibPresets().forEach(function(pr){
var b=document.createElement("button");b.className="edLibItem";
var im=document.createElement("img");im.src=pr.dataUrl;b.appendChild(im);
var s=document.createElement("span");s.textContent=pr.name;b.appendChild(s);
b.onclick=function(){var m={id:uid(),kind:"image",name:"lib-"+pr.name.toLowerCase()+".png",size:20000,mime:"image/png",dataUrl:pr.dataUrl};p.media.unshift(m);p.updated=now();save();addLayerFromMedia(m.id,{x:50,y:50,start:edPlay.t,track:edActiveTool==="overlay"?"overlay":(edUploadTargetTrack||"V1")})};
lg.appendChild(b);
});
body.appendChild(lg);return;
}
if(edActiveSub==="ai_frame"){
  var row=document.createElement("div");row.style.cssText="display:flex;gap:8px;align-items:center;margin-bottom:8px;flex-wrap:wrap";
  var inp=document.createElement("input");inp.className="inp";inp.id="edImagePromptEl";inp.style.flex="1";inp.style.minWidth="180px";inp.placeholder="Describe a cinematic frame to generate via Gemini...";
  var btn=document.createElement("button");btn.className="btn btn-primary btn-sm";btn.innerHTML=icon("spark",14)+"<span>Generate Image</span>";
  btn.onclick=async function(){
    var pr=(inp.value||"cinematic b-roll frame").trim();
    btn.disabled=true;btn.innerHTML=icon("spark",14)+"<span>Generating…</span>";
    try{
      var rSrc=c?clipSrc(c):"";
      var ref=(c&&(c.kind==="image"||c.kind==="overlay")&&rSrc&&rSrc.indexOf("data:")===0)?rSrc:null;
      var r=await AI.generateImage(pr,ref,edAspect());
      var m={id:uid(),kind:"image",name:"ai-"+pr.slice(0,18)+".png",size:50000,mime:"image/png",dataUrl:r.dataUrl};
      p.media.unshift(m);p.updated=now();save();
      addLayerFromMedia(m.id,{x:50,y:50,start:edPlay.t,track:edActiveTool==="overlay"?"overlay":undefined});
      toast("AI frame added");
    }catch(e){toast(e&&e.message?e.message:"Image generation failed")}
    btn.disabled=false;btn.innerHTML=icon("spark",14)+"<span>Generate Image</span>";
  };
  row.appendChild(inp);row.appendChild(btn);body.appendChild(row);return;
}
if(edActiveSub==="voiceover"){
  var st=AI.settings(p);
  var vWrap=document.createElement("div");vWrap.style.cssText="display:flex;flex-direction:column;gap:10px";
  var vr=document.createElement("div");vr.style.cssText="display:flex;gap:8px;align-items:center;flex-wrap:wrap";
  var vinp=document.createElement("input");vinp.className="inp";vinp.id="edVoiceTextEl";vinp.style.flex="1";vinp.style.minWidth="180px";vinp.placeholder="Type script — try {excited}hello!{sad voice} oh no... for emotion shifts (Gemini 2.5 TTS)...";
  var charOpts=VOICE_CHARACTERS.map(function(c){return[c.id,"◉ "+c.name]});
  var voiceOpts=(DB.clonedVoices||[]).map(function(v){return[v.id,"★ "+v.name+" ("+(v.detectedLanguage||"Cloned")+")"]}).concat(charOpts).concat(VOICES.map(function(v){return[v,v]}));
  var vsel=document.createElement("select");vsel.className="inp";vsel.style.width="150px";fillSelect(vsel,voiceOpts,st.voice||"Kore");
  var lsel=document.createElement("select");lsel.className="inp";lsel.style.width="135px";fillSelect(lsel,LANGS,"Original (Auto-detect)");
  var vStyle=document.createElement("input");vStyle.className="inp";vStyle.style.flex="1";vStyle.style.minWidth="160px";vStyle.placeholder="Optional style/emotion (e.g. warm documentary, excited)...";
  var vbtn=document.createElement("button");vbtn.className="btn btn-primary btn-sm";vbtn.innerHTML=icon("mic",14)+"<span>Generate Voice</span>";
  vbtn.onclick=async function(){
    var t=(vinp.value||"").trim();
    if(!t){toast("Type voiceover script first");return}
    vbtn.disabled=true;vbtn.innerHTML=icon("mic",14)+"<span>Synthesizing…</span>";
    try{
      var res=await AI.speak(t,vsel.value,vStyle.value.trim(),lsel.value);
      var m={id:uid(),kind:"audio",name:"voice-"+String(res.voice||"ai").toLowerCase()+".wav",size:Math.round((res.dataUrl||"").length*0.75),mime:"audio/wav",dataUrl:res.dataUrl,dur:res.duration||4};
      p.media.unshift(m);
      var E=ed();
      var nc={id:uid(),kind:"audio",mediaId:m.id,src:res.dataUrl,name:(res.voice||"AI")+": "+t.slice(0,22),start:edPlay.t,dur:res.duration||4,text:t,x:50,y:90,scale:100};
      E.clips.push(normLayer(nc));edPushHist();E.sel=nc.id;edActiveLane="A1";p.updated=now();save();renderEditor();
      toast("Gemini voiceover added ("+(res.duration||4)+"s)");
    }catch(e){toast(e&&e.message?e.message:"Voiceover failed")}
    vbtn.disabled=false;vbtn.innerHTML=icon("mic",14)+"<span>Generate Voice</span>";
  };
  vr.appendChild(vinp);vr.appendChild(vsel);vr.appendChild(lsel);
  var vr2=document.createElement("div");vr2.style.cssText="display:flex;gap:8px;align-items:center;flex-wrap:wrap";
  vr2.appendChild(vStyle);vr2.appendChild(vbtn);
  vWrap.appendChild(vr);vWrap.appendChild(vr2);

  // Voice Cloning from existing project video/audio or uploaded sample
  var cloneBox=document.createElement("div");cloneBox.style.cssText="border-top:1px solid rgba(148,163,184,.16);padding-top:9px;display:flex;gap:8px;align-items:center;flex-wrap:wrap";
  var avList=(p.media||[]).filter(function(m){return m.kind==="audio"||m.kind==="video"});
  var cSel=document.createElement("select");cSel.className="inp";cSel.style.flex="1";cSel.style.minWidth="150px";
  fillSelect(cSel,avList.length?avList.map(function(m){return[m.id,(m.name||m.kind).slice(0,28)]}):[["","Upload audio/video first"]],avList[0]?avList[0].id:"");
  var cName=document.createElement("input");cName.className="inp";cName.style.width="140px";cName.placeholder="Cloned voice name";
  var cBtn=document.createElement("button");cBtn.className="btn btn-ghost btn-sm";cBtn.innerHTML=icon("spark",14)+"<span>Clone Voice</span>";
  cBtn.onclick=async function(){
    var target=avList.find(function(m){return m.id===cSel.value});
    if(!target){toast("Upload or add a video/audio clip first");return}
    cBtn.disabled=true;cBtn.innerHTML=icon("spark",14)+"<span>Analyzing voice…</span>";
    try{
      var r=await AI.cloneVoice(target,cName.value.trim()||((target.name||"Speaker").replace(/\.[^.]+$/,"")+" Voice"),"","",function(s){toast(s)});
      if(r&&r.profile){
        DB.clonedVoices.unshift(r.profile);save();
        toast('Cloned "'+r.profile.name+'" ('+r.profile.detectedLanguage+')');
        renderToolOverlay();
      }
    }catch(e){toast(e&&e.message?e.message:"Voice cloning failed")}
    cBtn.disabled=false;cBtn.innerHTML=icon("spark",14)+"<span>Clone Voice</span>";
  };
  cloneBox.appendChild(cSel);cloneBox.appendChild(cName);cloneBox.appendChild(cBtn);
  vWrap.appendChild(cloneBox);
  body.appendChild(vWrap);return;
}
if(edActiveSub==="ai_captions"){
  var capWrap=document.createElement("div");capWrap.style.cssText="display:flex;flex-direction:column;gap:10px";
  // Real audio/video transcription & multilingual translation via gemini-3.5-transcribe
  var avMedia=(p.media||[]).filter(function(m){return m.kind==="video"||m.kind==="audio"});
  var trRow=document.createElement("div");trRow.style.cssText="display:flex;gap:8px;align-items:center;flex-wrap:wrap";
  var trSel=document.createElement("select");trSel.className="inp";trSel.style.flex="1";trSel.style.minWidth="150px";
  fillSelect(trSel,avMedia.length?avMedia.map(function(m){return[m.id,(m.name||m.kind).slice(0,28)]}):[["","No video/audio in project yet"]],avMedia[0]?avMedia[0].id:"");
  var trLang=document.createElement("select");trLang.className="inp";trLang.style.width="150px";fillSelect(trLang,LANGS,"Original (Auto-detect)");
  var trBtn=document.createElement("button");trBtn.className="btn btn-primary btn-sm";trBtn.innerHTML=icon("mic",14)+"<span>Transcribe Media</span>";
  trBtn.onclick=async function(){
    var target=avMedia.find(function(m){return m.id===trSel.value});
    if(!target){toast("Add a video or audio clip to transcribe first");return}
    trBtn.disabled=true;trBtn.innerHTML=icon("mic",14)+"<span>Listening…</span>";
    try{
      var res=await AI.transcribeMedia(target,trLang.value,function(s){toast(s)});
      var segs=res.segments||[];
      if(!segs.length){toast("No spoken dialogue detected");trBtn.disabled=false;trBtn.innerHTML=icon("mic",14)+"<span>Transcribe Media</span>";return}
      var E=ed();edPushHist();
      segs.forEach(function(sg){
        var cl={id:uid(),kind:"text",src:"",name:"subtitle",start:Math.max(0,+sg.start||0),dur:Math.max(0.6,+sg.dur||2.5),text:String(sg.text||""),x:50,y:82,scale:100,fontSize:28,color:"#ffffff",textBg:"rgba(2,6,23,.72)"};
        E.clips.push(normLayer(cl));E.sel=cl.id;
      });
      edActiveLane="T1";p.updated=now();save();renderEditor();
      toast("Transcribed "+segs.length+" captions ("+(res.detectedLanguage||"Auto")+")");
    }catch(e){toast(e&&e.message?e.message:"Transcription failed")}
    trBtn.disabled=false;trBtn.innerHTML=icon("mic",14)+"<span>Transcribe Media</span>";
  };
  trRow.appendChild(trSel);trRow.appendChild(trLang);trRow.appendChild(trBtn);
  capWrap.appendChild(trRow);

  // Script/topic-based caption generator
  var cr=document.createElement("div");cr.style.cssText="border-top:1px solid rgba(148,163,184,.16);padding-top:9px;display:flex;gap:8px;align-items:center;flex-wrap:wrap";
  var cinp=document.createElement("input");cinp.className="inp";cinp.style.flex="1";cinp.style.minWidth="180px";cinp.placeholder="Or generate captions from a topic/script...";
  cinp.value=p.name||"";
  var cbtn=document.createElement("button");cbtn.className="btn btn-ghost btn-sm";cbtn.innerHTML=icon("spark",14)+"<span>Write Captions</span>";
  cbtn.onclick=async function(){
    var topic=(cinp.value||p.name||"Product launch").trim();
    cbtn.disabled=true;cbtn.innerHTML=icon("spark",14)+"<span>Writing…</span>";
    try{
      var segs=await AI.generateCaptions(topic,edTotal(),trLang.value);
      var E=ed();edPushHist();
      segs.forEach(function(sg){
        var cl={id:uid(),kind:"text",src:"",name:"caption",start:Math.max(0,+sg.start||0),dur:Math.max(0.8,+sg.dur||2.5),text:String(sg.text||""),x:50,y:82,scale:100,fontSize:28,color:"#ffffff",textBg:"rgba(2,6,23,.72)"};
        E.clips.push(normLayer(cl));E.sel=cl.id;
      });
      edActiveLane="T1";p.updated=now();save();renderEditor();toast("Added "+segs.length+" AI captions");
    }catch(e){toast(e&&e.message?e.message:"Auto captions failed")}
    cbtn.disabled=false;cbtn.innerHTML=icon("spark",14)+"<span>Write Captions</span>";
  };
  cr.appendChild(cinp);cr.appendChild(cbtn);
  capWrap.appendChild(cr);
  body.appendChild(capWrap);return;
}
if(edActiveSub==="transcript"){
var arr=edLayers().filter(function(x){return x.kind==="text"}).sort(function(a,b){return(+a.start||0)-(+b.start||0)});
if(!arr.length){var em2=document.createElement("div");em2.className="empty";em2.style.padding="16px";em2.textContent="No captions yet — tap Add Caption or AI Captions.";body.appendChild(em2);return}
arr.forEach(function(item){
var r=document.createElement("div");r.className="edScriptRow";
var b=document.createElement("b");b.textContent=fmtMS(item.start);r.appendChild(b);
var s=document.createElement("span");s.textContent=item.text||item.name||"caption";r.appendChild(s);
r.onclick=function(){ed().sel=item.id;save();edSeek(+item.start||0);renderTimeline();edActiveSub="text_edit";renderBottomBar();renderToolOverlay()};
body.appendChild(r);
});return;
}
if(edActiveSub==="layers"){
var allL=edLayers().slice().reverse();
if(!allL.length){body.innerHTML='<div class="empty" style="padding:16px">No layers yet. Add media, text, or audio from the bottom bar.</div>';return}
allL.forEach(function(item){
var r=document.createElement("div");r.className="edLRow"+(ed().sel===item.id?" sel":"");
var eye=document.createElement("button");eye.className="miniIconBtn";eye.innerHTML=icon(item.visible===false?"eyeOff":"eye",13);
eye.onclick=function(e){e.stopPropagation();edPushHist();item.visible=item.visible===false?true:false;save();buildStage();paintStage();renderToolOverlay()};
r.appendChild(eye);
var nm=document.createElement("div");nm.className="nm";nm.textContent=(item.name||item.kind)+" · "+fmtMS(item.start);r.appendChild(nm);
var upB=document.createElement("button");upB.className="miniIconBtn";upB.textContent="Up";
upB.onclick=function(e){e.stopPropagation();edPushHist();var ls=ed().clips,idx=ls.indexOf(item);if(idx>=0&&idx<ls.length-1){ls.splice(idx,1);ls.splice(idx+1,0,item);save();buildStage();paintStage();renderTimeline();renderToolOverlay()}};
r.appendChild(upB);
var dnB=document.createElement("button");dnB.className="miniIconBtn";dnB.textContent="Down";
dnB.onclick=function(e){e.stopPropagation();edPushHist();var ls=ed().clips,idx=ls.indexOf(item);if(idx>0){ls.splice(idx,1);ls.splice(idx-1,0,item);save();buildStage();paintStage();renderTimeline();renderToolOverlay()}};
r.appendChild(dnB);
r.onclick=function(){ed().sel=item.id;save();markSel();renderTimeline();renderToolOverlay()};
body.appendChild(r);
});return;
}
if(!c){body.innerHTML='<div class="empty" style="padding:18px">Select a clip on the timeline to edit its properties.</div>';return}
if(edActiveSub==="speed"){
  /* CapCut-style speed panel (ref Screenshot_20261119-150632): Duration X -> Y,
     piecewise-log ruler 0.1x-100x, mode pill, pitch toggle footer.
     Changing speed rescales clip duration (same source range); later clips on
     the lane ripple by the delta on commit, like CapCut. */
  var SPD_MAJ=[0.1,1,2,5,10,100];
  var SPD_LBL=["0.1x","1x","2x","5x","10x","100x"];
  var spdClamp=function(v){return Math.max(0.1,Math.min(100,+v||1))};
  var spdQuant=function(v){v=spdClamp(v);return v<10?Math.round(v*100)/100:Math.round(v)};
  var spdPos=function(v){v=spdClamp(v);for(var si=0;si<5;si++){if(v<=SPD_MAJ[si+1]||si===4){var sf=(Math.log(v)-Math.log(SPD_MAJ[si]))/(Math.log(SPD_MAJ[si+1])-Math.log(SPD_MAJ[si]));sf=Math.max(0,Math.min(1,sf));return (si+sf)/5}}return 0};
  var spdFromPos=function(p){p=Math.max(0,Math.min(1,p));var seg=Math.min(4,Math.floor(p*5)),fr=p*5-seg;return Math.exp(Math.log(SPD_MAJ[seg])+fr*(Math.log(SPD_MAJ[seg+1])-Math.log(SPD_MAJ[seg])))};
  var spdFmtDur=function(x){return (Math.round((+x||0)*10)/10).toFixed(1)+"s"};
  var spdFmtVal=function(v){return (v<10?String(Math.round(v*100)/100):String(Math.round(v)))+"x"};
  var speedable=["video","audio","overlay","image"].indexOf(c.kind)>=0;
  var srcDur=Math.max(0.2,(+c.dur||0)*spdClamp(c.speed||1));
  var startDur=+c.dur||0,histPushed=false,dragging=false,dragMoved=false;
  var panel=document.createElement("div");panel.className="edSpeedPanel"+(speedable?"":" edSpeedDisabled");
  var durRow=document.createElement("div");durRow.className="edSpeedDur";
  durRow.innerHTML="<span>Duration:</span><b>"+spdFmtDur(srcDur)+"</b><span class=\"arr\">→</span><b class=\"edSpeedDurNew\">"+spdFmtDur(c.dur)+"</b><span class=\"edSpeedClip\">"+esc(c.name||c.kind)+"</span>";
  panel.appendChild(durRow);
  var durNewEl=durRow.querySelector(".edSpeedDurNew");
  var mid=document.createElement("div");mid.className="edSpeedMid";
  var wrap=document.createElement("div");wrap.className="edSpeedRulerWrap";
  var ruler=document.createElement("div");ruler.className="edSpeedRuler";ruler.tabIndex=0;
  ruler.setAttribute("role","slider");ruler.setAttribute("aria-label","Playback speed");ruler.setAttribute("aria-valuemin","0.1x");ruler.setAttribute("aria-valuemax","100x");
  var sLine=document.createElement("div");sLine.className="edSpeedLine";ruler.appendChild(sLine);
  for(var si2=0;si2<5;si2++){[0.25,0.5,0.75].forEach(function(fr){var tk=document.createElement("div");tk.className="edSpeedTick min";tk.style.left=(((si2+fr)/5)*100)+"%";ruler.appendChild(tk)})}
  SPD_MAJ.forEach(function(mv,mi){
    var pp=(mi/5)*100;
    var tk2=document.createElement("div");tk2.className="edSpeedTick maj";tk2.style.left=pp+"%";ruler.appendChild(tk2);
    var lb=document.createElement("button");lb.type="button";lb.className="edSpeedLbl";lb.textContent=SPD_LBL[mi];lb.style.left=pp+"%";
    if(mi===0)lb.style.transform="translateX(-15%)";else if(mi===SPD_MAJ.length-1)lb.style.transform="translateX(-85%)";
    lb.addEventListener("pointerdown",function(e){e.stopPropagation()});
    lb.onclick=function(){if(!speedable)return;if(!histPushed){edPushHist();histPushed=true}spdApply(SPD_MAJ[mi]);spdCommit()};
    ruler.appendChild(lb);
  });
  var bubble=document.createElement("div");bubble.className="edSpeedBubble";ruler.appendChild(bubble);
  var handle=document.createElement("div");handle.className="edSpeedHandle";ruler.appendChild(handle);
  wrap.appendChild(ruler);mid.appendChild(wrap);
  panel.appendChild(mid);
  if(!speedable){var sNote=document.createElement("div");sNote.className="edSpeedOffNote";sNote.textContent="Speed applies to video & audio clips — select one on the timeline.";panel.appendChild(sNote)}
  var foot=document.createElement("div");foot.className="edSpeedFoot";
  var pitchBtn=document.createElement("button");pitchBtn.type="button";pitchBtn.className="edSpeedPitch"+(c.pitch?" on":"");
  pitchBtn.innerHTML="<span class=\"radio\"></span><span>Change audio pitch</span>";
  if(!speedable||c.kind==="image")pitchBtn.disabled=true;
  pitchBtn.onclick=function(){if(pitchBtn.disabled)return;edPushHist();c.pitch=!c.pitch;pitchBtn.classList.toggle("on",!!c.pitch);save();paintStage()};
  var footTitle=document.createElement("div");footTitle.className="edSpeedFootTitle";footTitle.textContent="Speed";
  var doneBtn=document.createElement("button");doneBtn.type="button";doneBtn.className="edSpeedDone";doneBtn.title="Done";doneBtn.innerHTML=icon("check",20);
  doneBtn.onclick=function(){save();renderTimeline();paintStage();updateTimeEl();closeToolOverlay()};
  foot.appendChild(pitchBtn);foot.appendChild(footTitle);foot.appendChild(doneBtn);panel.appendChild(foot);
  function spdPaint(v){var pp=spdPos(v)*100;durNewEl.textContent=spdFmtDur(c.dur);handle.style.left=pp+"%";bubble.style.left=pp+"%";bubble.textContent=spdFmtVal(v);ruler.setAttribute("aria-valuenow",spdFmtVal(v))}
  function spdApply(v){v=spdQuant(v);c.speed=v;c.dur=Math.max(0.2,Math.round((srcDur/v)*100)/100);spdPaint(v);paintStage()}
  function spdCommit(){var delta=Math.round(((+c.dur||0)-startDur)*100)/100;if(Math.abs(delta)>=0.01){var lane=laneIdForClip(c),oldEnd=(+c.start||0)+startDur;edLayers().forEach(function(x){if(x!==c&&laneIdForClip(x)===lane&&(+x.start||0)>=oldEnd-0.01)x.start=Math.max(0,Math.round(((+x.start||0)+delta)*100)/100)})}startDur=+c.dur||0;save();renderTimeline();paintStage();updateTimeEl()}
  function spdFromEvent(e){var r=ruler.getBoundingClientRect(),p=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width)),v=spdFromPos(p);for(var si3=0;si3<SPD_MAJ.length;si3++){if(Math.abs(spdPos(SPD_MAJ[si3])-p)<0.015){v=SPD_MAJ[si3];break}}if(!histPushed){edPushHist();histPushed=true}dragMoved=true;spdApply(v)}
  ruler.addEventListener("pointerdown",function(e){if(!speedable)return;e.preventDefault();dragging=true;dragMoved=false;ruler.classList.add("dragging");try{ruler.setPointerCapture(e.pointerId)}catch(err){}spdFromEvent(e)});
  ruler.addEventListener("pointermove",function(e){if(dragging)spdFromEvent(e)});
  var spdEnd=function(){if(!dragging)return;dragging=false;ruler.classList.remove("dragging");if(dragMoved)spdCommit()};
  ruler.addEventListener("pointerup",spdEnd);ruler.addEventListener("pointercancel",spdEnd);
  ruler.addEventListener("focus",function(){histPushed=false});
  ruler.addEventListener("keydown",function(e){if(!speedable)return;var cur=spdClamp(c.speed||1),nv=null;
    if(e.key==="ArrowRight"||e.key==="ArrowUp")nv=cur*1.05;else if(e.key==="ArrowLeft"||e.key==="ArrowDown")nv=cur/1.05;else if(e.key==="Home")nv=1;else return;
    e.preventDefault();if(!histPushed){edPushHist();histPushed=true}dragMoved=true;spdApply(nv);});
  ruler.addEventListener("keyup",function(){if(dragMoved){spdCommit();dragMoved=false}});
  ruler.addEventListener("blur",function(){if(dragMoved){spdCommit();dragMoved=false}});
  spdPaint(spdClamp(c.speed||1));
  body.appendChild(panel);return;
}
if(edActiveSub==="fade"){
  var fg=document.createElement("div");fg.className="edSetGrid";
  fg.appendChild(makeSlider("Fade In",c.fadeIn||0,0,3,0.1,"s",function(v){c.fadeIn=v;save();paintStage()}));
  fg.appendChild(makeSlider("Fade Out",c.fadeOut||0,0,3,0.1,"s",function(v){c.fadeOut=v;save();paintStage()}));
  body.appendChild(fg);return;
}
if(edActiveSub==="timing"){
var tg=document.createElement("div");tg.className="edSetGrid";
tg.appendChild(makeNum("Start (s)",c.start,0.1,0,function(v){c.start=Math.max(0,v);save();renderTimeline();paintStage();updateTimeEl()}));
tg.appendChild(makeNum("Duration (s)",c.dur,0.1,0.2,function(v){c.dur=Math.max(0.2,v);save();renderTimeline();paintStage();updateTimeEl()}));
tg.appendChild(makeNum("Layer Name",0,1,0,function(){}));
var nameWrap=tg.lastChild;nameWrap.innerHTML="";var nl=document.createElement("label");nl.textContent="Clip Name";nameWrap.appendChild(nl);var ni=document.createElement("input");ni.className="inp";ni.value=c.name||"";ni.onchange=function(){edPushHist();c.name=ni.value;save();renderTimeline();renderToolOverlay()};nameWrap.appendChild(ni);
body.appendChild(tg);return;
}
if(edActiveSub==="transform"){
  /* CapCut Basic transform panel (ref 151824/151839/151841): Position | Zoom | Rotate
     ruler tabs + Reset/Basic/✓ footer. Writes c.x/c.y/c.scale/c.rotation/flipH/flipV. */
  var panel=document.createElement("div");panel.className="edAdjPanel";
  var tabs=document.createElement("div");tabs.className="edAdjTabs";
  [["position","Position"],["zoom","Zoom"],["rotate","Rotate"]].forEach(function(t){
    var b=document.createElement("button");b.type="button";b.className="edAdjTab"+(edAdjTab===t[0]?" on":"");b.textContent=t[1];
    b.onclick=function(){edAdjTab=t[0];renderToolOverlay()};tabs.appendChild(b);
  });
  panel.appendChild(tabs);
  var adjBody=document.createElement("div");adjBody.className="edAdjBody";
  function adjRulerRow(lbl,min,max,getVal,setVal,fmt){
    var row=document.createElement("div");row.className="edAdjRow";
    if(lbl){var l=document.createElement("span");l.className="edAdjRowLbl";l.textContent=lbl;row.appendChild(l)}
    var strip=document.createElement("div");strip.className="edAdjStrip";strip.tabIndex=0;
    strip.setAttribute("role","slider");strip.setAttribute("aria-label",lbl||"Adjust");strip.setAttribute("aria-valuemin",min);strip.setAttribute("aria-valuemax",max);
    var NT=81;
    for(var ti=0;ti<NT;ti++){var tick=document.createElement("i");tick.className="edAdjTick"+(ti%10===0?" maj":"");tick.style.left=(ti/(NT-1)*100)+"%";strip.appendChild(tick)}
    var hdl=document.createElement("div");hdl.className="edAdjHandle";strip.appendChild(hdl);
    var val=document.createElement("span");val.className="edAdjVal";
    row.appendChild(strip);row.appendChild(val);
    var hist=false,dragging=false;
    function show(){var v=getVal();hdl.style.left=(((v-min)/(max-min))*100)+"%";val.textContent=fmt(v);strip.setAttribute("aria-valuenow",fmt(v))}
    function apply(v){v=Math.max(min,Math.min(max,Math.round(v)));setVal(v);show();paintStage()}
    function fromEvent(e){var r=strip.getBoundingClientRect();var p=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));var v=min+p*(max-min);if(Math.abs(v)<(max-min)*0.008)v=0;if(!hist){edPushHist();hist=true}apply(v)}
    strip.addEventListener("pointerdown",function(e){e.preventDefault();dragging=true;try{strip.setPointerCapture(e.pointerId)}catch(err){}fromEvent(e)});
    strip.addEventListener("pointermove",function(e){if(dragging)fromEvent(e)});
    var adjEnd=function(){if(!dragging)return;dragging=false;save()};
    strip.addEventListener("pointerup",adjEnd);strip.addEventListener("pointercancel",adjEnd);
    strip.addEventListener("focus",function(){hist=false});
    strip.addEventListener("keydown",function(e){
      if(e.key==="ArrowRight"||e.key==="ArrowUp"){e.preventDefault();if(!hist){edPushHist();hist=true}apply(getVal()+1);save()}
      else if(e.key==="ArrowLeft"||e.key==="ArrowDown"){e.preventDefault();if(!hist){edPushHist();hist=true}apply(getVal()-1);save()}
      else if(e.key==="Home"){e.preventDefault();if(!hist){edPushHist();hist=true}apply(0);save()}
    });
    show();
    adjBody.appendChild(row);
    return row;
  }
  if(edAdjTab==="position"){
    adjRulerRow("X axis",-50,50,function(){return Math.round((+c.x||50)-50)},function(v){c.x=50+v},function(v){return ""+v});
    adjRulerRow("Y axis",-50,50,function(){return Math.round((+c.y||50)-50)},function(v){c.y=50+v},function(v){return ""+v});
    var flips=document.createElement("div");flips.className="edAdjFlips";
    [["Flip horizontal","flipH"],["Flip vertical","flipV"]].forEach(function(f){
      var b=document.createElement("button");b.type="button";b.className="edAdjChip"+(c[f[1]]?" on":"");b.textContent=f[0];
      b.onclick=function(){edPushHist();c[f[1]]=!c[f[1]];save();paintStage();renderToolOverlay()};flips.appendChild(b);
    });
    adjBody.appendChild(flips);
  }else if(edAdjTab==="zoom"){
    adjRulerRow(null,10,300,function(){return Math.round(+c.scale||100)},function(v){c.scale=v},function(v){return v+"%"});
  }else{
    adjRulerRow(null,-180,180,function(){return Math.round(+c.rotation||0)},function(v){c.rotation=v},function(v){return v+"°"});
  }
  panel.appendChild(adjBody);
  var foot=document.createElement("div");foot.className="edAdjFoot";
  var resetBtn=document.createElement("button");resetBtn.type="button";resetBtn.className="edAdjReset";resetBtn.innerHTML=icon("regen",13)+"<span>Reset</span>";
  resetBtn.onclick=function(){edPushHist();c.x=50;c.y=50;c.scale=100;c.rotation=0;c.flipH=false;c.flipV=false;save();paintStage();renderToolOverlay()};
  var footTitle=document.createElement("div");footTitle.className="edAdjFootTitle";footTitle.textContent="Basic";
  var doneBtn=document.createElement("button");doneBtn.type="button";doneBtn.className="edAdjDone";doneBtn.title="Done";doneBtn.innerHTML=icon("check",20);
  doneBtn.onclick=function(){save();closeToolOverlay()};
  foot.appendChild(resetBtn);foot.appendChild(footTitle);foot.appendChild(doneBtn);panel.appendChild(foot);
  body.appendChild(panel);return;
}
if(edActiveSub==="volume"){
body.appendChild(makeSlider("Clip Volume",c.volume==null?100:c.volume,0,100,1,"%",function(v){c.volume=v;save();paintStage()}));
return;
}
if(edActiveSub==="opacity"){
body.appendChild(makeSlider("Opacity",c.opacity==null?100:c.opacity,0,100,1,"%",function(v){c.opacity=v;save();paintStage()}));
return;
}
if(edActiveSub==="text_edit"){
if(c.kind!=="text"){body.innerHTML='<div class="empty" style="padding:16px">Selected layer is not a text clip. Select a Text clip on the T1 track or tap Add Text.</div>';return}
var ta=document.createElement("textarea");ta.className="inp";ta.rows=3;ta.value=c.text||"";
ta.oninput=function(){c.text=ta.value;save();buildStage();paintStage();renderTimeline()};
ta.onchange=function(){edPushHist();save()};
body.appendChild(field("Caption / Text Content",ta));return;
}
if(edActiveSub==="text_style"){
if(c.kind!=="text"){body.innerHTML='<div class="empty" style="padding:16px">Select a Text clip on the timeline to customize font size and style.</div>';return}
var sg=document.createElement("div");sg.className="edSetGrid";
sg.appendChild(makeSlider("Font Size",c.fontSize||28,10,96,1,"px",function(v){c.fontSize=v;save();paintStage()}));
var cw=document.createElement("div");cw.className="edSliderRow";
var ct=document.createElement("div");ct.className="edSliderTop";ct.innerHTML="<span>Text Color</span><b>"+esc(c.color||"#ffffff")+"</b>";cw.appendChild(ct);
var sw=document.createElement("div");sw.className="edChipRow";sw.style.marginTop="4px";
["#ffffff","#fde047","#38bdf8","#f472b6","#4ade80","#000000"].forEach(function(col){
var b=document.createElement("button");b.style.cssText="width:24px;height:24px;border-radius:50%;border:2px solid "+(c.color===col?"#fff":"rgba(255,255,255,.25)")+";background:"+col;
b.onclick=function(){edPushHist();c.color=col;save();paintStage();renderToolOverlay()};sw.appendChild(b);
});
var ci=document.createElement("input");ci.type="color";ci.value=c.color||"#ffffff";ci.style.cssText="width:28px;height:24px;border:0;background:transparent;padding:0";
ci.oninput=function(){c.color=ci.value;save();paintStage();ct.querySelector("b").textContent=ci.value};sw.appendChild(ci);
cw.appendChild(sw);sg.appendChild(cw);
var bgw=document.createElement("div");bgw.className="edSliderRow";
bgw.innerHTML='<div class="edSliderTop"><span>Background Pill &amp; Align</span></div>';
var bgRow=document.createElement("div");bgRow.className="edChipRow";bgRow.style.marginTop="6px";
[["None",""],["Dark","rgba(2,6,23,.75)"],["Indigo","rgba(79,70,229,.88)"],["Yellow","#facc15"]].forEach(function(bg){
  var b=document.createElement("button");b.className="edPresetChip"+((c.textBg||"")===bg[1]?" active":"");b.style.padding="4px 9px";b.style.fontSize="11px";b.textContent=bg[0];
  b.onclick=function(){edPushHist();c.textBg=bg[1];save();paintStage();renderToolOverlay()};bgRow.appendChild(b);
});
["left","center","right"].forEach(function(al){
  var b=document.createElement("button");b.className="edPresetChip"+((c.textAlign||"center")===al?" active":"");b.style.padding="4px 9px";b.style.fontSize="11px";b.textContent=al.toUpperCase();
  b.onclick=function(){edPushHist();c.textAlign=al;save();paintStage();renderToolOverlay()};bgRow.appendChild(b);
});
bgw.appendChild(bgRow);sg.appendChild(bgw);
body.appendChild(sg);return;
}
if(edActiveSub==="fx_presets"||edActiveSub==="filter_presets"){
edCapFxGrid(body,c,edActiveSub==="fx_presets"?ED_FX_LIST_V2:ED_FILTER_LIST_V2,edActiveSub==="filter_presets");return;
}
if(edActiveSub==="adjust_all"){
  var adjPanel=document.createElement("div");adjPanel.className="edAdjColorPanel";
  var adjHead=document.createElement("div");adjHead.className="edAdjColorHead";
  [["Presets","filters","filter_presets",true],["Filters","filters","filter_presets",false],["Adjust",null,null,false],["Video quality","edit","quality",false]].forEach(function(t){
    var tb=document.createElement("button");tb.type="button";tb.className="edAdjColorTab"+(t[1]?"":" on");tb.textContent=t[0];
    if(t[3]){var dt=document.createElement("span");dt.className="edAdjColorDot";tb.appendChild(dt)}
    tb.onclick=function(){if(t[1])openToolSub(t[1],t[2])};
    adjHead.appendChild(tb);
  });
  var adjDoneB=document.createElement("button");adjDoneB.type="button";adjDoneB.className="edAdjColorDone";adjDoneB.title="Done";adjDoneB.innerHTML=icon("check",18);
  adjDoneB.onclick=function(){save();closeToolOverlay()};
  adjHead.appendChild(adjDoneB);adjPanel.appendChild(adjHead);
  var adjSubRow=document.createElement("div");adjSubRow.className="edAdjColorSubs";
  [["smart","Smart"],["customize","Customize"]].forEach(function(t){
    var sb=document.createElement("button");sb.type="button";sb.className="edAdjColorSub"+(edColorMode===t[0]?" on":"");sb.textContent=t[1];
    sb.onclick=function(){edColorMode=t[0];renderToolOverlay()};
    adjSubRow.appendChild(sb);
  });
  adjPanel.appendChild(adjSubRow);
  var adjKindOk=!!c&&["video","image","overlay","effect","filter"].indexOf(c.kind)>=0;
  if(edColorMode==="smart"){
    var smWrap=document.createElement("div");smWrap.className="edAdjSmart";
    var smP=document.createElement("p");smP.textContent=adjKindOk?"Smart gives this clip a balanced auto-enhance — a touch of brightness, contrast, saturation, clarity and shadow lift. Fine-tune afterwards in Customize.":"Select a video or image clip to use Smart adjust.";
    smWrap.appendChild(smP);
    if(adjKindOk){
      var smB=document.createElement("button");smB.type="button";smB.className="edAdjSmartBtn";smB.innerHTML=icon("spark",15)+"<span>Apply Smart look</span>";
      smB.onclick=function(){edPushHist();edAdjSet(c,"brightness",6);edAdjSet(c,"contrast",12);edAdjSet(c,"saturation",14);edAdjSet(c,"brilliance",18);edAdjSet(c,"sharpen",22);edAdjSet(c,"clarity",16);edAdjSet(c,"highlights",8);edAdjSet(c,"shadows",20);edAdjSet(c,"whites",6);edAdjSet(c,"blacks",4);edAdjSet(c,"temp",4);edAdjSet(c,"graphs",10);save();paintStage();renderToolOverlay();toast("Smart look applied")};
      smWrap.appendChild(smB);
    }
    adjPanel.appendChild(smWrap);
  }else if(!adjKindOk){
    var adjNote=document.createElement("div");adjNote.className="edAdjColorNote";adjNote.textContent="Adjust applies to video and image clips — select one on the timeline (or an effect/filter clip).";
    adjPanel.appendChild(adjNote);
  }else{
    var adjProw=document.createElement("div");adjProw.className="edAdjParamRow";
    var adjParamBtns={};
    ED_ADJ_PARAMS.forEach(function(p){
      var pb=document.createElement("button");pb.type="button";pb.className="edAdjParamBtn"+(edColorParam===p.id?" on":"")+(edAdjParamModified(c,p)?" modified":"");
      if(p.tag){var tg=document.createElement("span");tg.className="edAdjParamTag";tg.textContent=p.tag;pb.appendChild(tg)}
      var ico=document.createElement("span");ico.className="edAdjParamIco";
      if(p.text){var hs=document.createElement("span");hs.className="edAdjParamHsl";hs.textContent=p.text;ico.appendChild(hs)}
      else ico.innerHTML='<svg class="ic" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+p.svg+'</svg>';
      pb.appendChild(ico);
      var lb2=document.createElement("span");lb2.className="edAdjParamLbl";lb2.textContent=p.label;pb.appendChild(lb2);
      var md=document.createElement("span");md.className="edAdjParamMod";pb.appendChild(md);
      adjParamBtns[p.id]=pb;
      pb.onclick=function(){var sl=adjProw.scrollLeft;edColorParam=p.id;renderToolOverlay();var nr=document.querySelector(".edAdjParamRow");if(nr)nr.scrollLeft=sl};
      adjProw.appendChild(pb);
    });
    adjPanel.appendChild(adjProw);
    var adjSArea=document.createElement("div");adjSArea.className="edAdjSliderArea";
    var adjCurDef=edAdjParamDef(edColorParam);
    var adjModSync=function(){var b=adjParamBtns[edColorParam];if(b)b.classList.toggle("modified",edAdjParamModified(c,adjCurDef))};
    if(edColorParam==="hsl"){
      edAdjMakeSlider({parent:adjSArea,label:"Hue",min:-180,max:180,get:function(){return +c.hslH||0},set:function(v){c.hslH=v},fmt:function(v){return v+"°"},onMod:adjModSync});
      edAdjMakeSlider({parent:adjSArea,label:"Saturation",min:-100,max:100,get:function(){return +c.hslS||0},set:function(v){c.hslS=v},onMod:adjModSync});
      edAdjMakeSlider({parent:adjSArea,label:"Luminance",min:-100,max:100,get:function(){return +c.hslL||0},set:function(v){c.hslL=v},onMod:adjModSync});
    }else{
      (function(pd){edAdjMakeSlider({parent:adjSArea,label:null,min:pd.min,max:pd.max,get:function(){return edAdjGet(c,pd.id)},set:function(v){edAdjSet(c,pd.id,v)},fmt:function(v){return String(Math.round(v))},onMod:adjModSync})})(adjCurDef);
    }
    adjPanel.appendChild(adjSArea);
  }
  var adjFoot=document.createElement("div");adjFoot.className="edAdjColorFoot";
  var adjResetB=document.createElement("button");adjResetB.type="button";adjResetB.className="edAdjColorFootBtn";adjResetB.innerHTML=icon("regen",15)+"<span>Reset</span>";adjResetB.disabled=!adjKindOk;
  adjResetB.onclick=function(){edPushHist();edAdjResetAll(c);save();paintStage();renderToolOverlay();toast("Adjustments reset")};
  var adjAllB=document.createElement("button");adjAllB.type="button";adjAllB.className="edAdjColorFootBtn";adjAllB.innerHTML=icon("layers",15)+"<span>Apply to all</span>";adjAllB.disabled=!adjKindOk;
  adjAllB.onclick=function(){edPushHist();var n=edAdjCopyToAll(c);save();paintStage();toast("Applied adjustments to "+n+" clip"+(n===1?"":"s"))};
  adjFoot.appendChild(adjResetB);adjFoot.appendChild(adjAllB);adjPanel.appendChild(adjFoot);
  body.appendChild(adjPanel);return;
}
if(edActiveSub==="crop"){
  var panel=document.createElement("div");panel.className="edCropPanel";
  var cropOk=cropKindOk(c);
  if(!cropOk){
        var nn=document.createElement("div");nn.className="edCropNote";
    nn.textContent="Crop applies to video and image clips — select one on the timeline. (Position, scale and rotation for text/audio clips live in Transform.)";
    panel.appendChild(nn);body.appendChild(panel);paintCropGuide();return;
  }
  if(!((+edPlay.t||0)>=(+c.start||0)&&(+edPlay.t||0)<(+c.start||0)+(+c.dur||0)))edSeek(+c.start||0,true);
  /* scrub within the clip (frame under the crop guide) */
  var scrub=document.createElement("div");scrub.className="edCropScrub";
  var sT0=document.createElement("span");sT0.className="edCropScrubTime";sT0.textContent=fmtMS(0);
  var sTrack=document.createElement("div");sTrack.className="edCropScrubTrack";
  var sFill=document.createElement("div");sFill.className="edCropScrubFill";
  var sHdl=document.createElement("div");sHdl.className="edCropScrubHandle";
  sTrack.appendChild(sFill);sTrack.appendChild(sHdl);
  var sT1=document.createElement("span");sT1.className="edCropScrubTime";sT1.textContent=fmtMS(c.dur);
  scrub.appendChild(sT0);scrub.appendChild(sTrack);scrub.appendChild(sT1);panel.appendChild(scrub);
  edCropScrubRefs={handle:sHdl,fill:sFill,t0:sT0,t1:sT1};
  var scrubDrag=false;
  var scrubTo=function(e){var r=sTrack.getBoundingClientRect();var fr=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));edSeek((+c.start||0)+fr*(+c.dur||0))};
  sTrack.addEventListener("pointerdown",function(e){e.preventDefault();scrubDrag=true;try{sTrack.setPointerCapture(e.pointerId)}catch(err){}scrubTo(e)});
  sTrack.addEventListener("pointermove",function(e){if(scrubDrag)scrubTo(e)});
  sTrack.addEventListener("pointerup",function(){scrubDrag=false});sTrack.addEventListener("pointercancel",function(){scrubDrag=false});
    var cBody=document.createElement("div");cBody.className="edCropBody";
  /* Rotate ruler -40..40 */
  var rotHead=document.createElement("div");rotHead.className="edCropRotHead";
  var rotLbl=document.createElement("span");rotLbl.className="edCropSecLbl";rotLbl.textContent="Rotate";
  var rotVal=document.createElement("span");rotVal.className="edCropRotVal";
  rotHead.appendChild(rotLbl);rotHead.appendChild(rotVal);cBody.appendChild(rotHead);
  var rotRuler=document.createElement("div");rotRuler.className="edCropRotRuler";rotRuler.tabIndex=0;
  rotRuler.setAttribute("role","slider");rotRuler.setAttribute("aria-label","Rotate clip");rotRuler.setAttribute("aria-valuemin","-40");rotRuler.setAttribute("aria-valuemax","40");
  for(var dg=-40;dg<=40;dg+=2){var tk=document.createElement("div");tk.className="edCropTick "+(dg%10===0?"maj":"min");tk.style.left=(((dg+40)/80)*100)+"%";rotRuler.appendChild(tk)}
  for(var dg2=-40;dg2<=40;dg2+=10){var rl=document.createElement("span");rl.className="edCropRotLbl";rl.textContent=(dg2<0?"−"+(-dg2):dg2)+"°";rl.style.left=(((dg2+40)/80)*100)+"%";if(dg2===-40)rl.style.transform="translateX(-15%)";else if(dg2===40)rl.style.transform="translateX(-85%)";rotRuler.appendChild(rl)}
  var rotHandle=document.createElement("div");rotHandle.className="edCropRotHandle";rotRuler.appendChild(rotHandle);
  cBody.appendChild(rotRuler);
  var rotHist=false,rotDrag=false;
  function rotApply(deg){deg=Math.max(-40,Math.min(40,Math.round(+deg||0)));if(Math.abs(deg)<1)deg=0;c.rotation=deg;rotVal.textContent=deg+"°";rotHandle.style.left=(((deg+40)/80)*100)+"%";rotRuler.setAttribute("aria-valuenow",deg+"°");paintStage()}
  function rotFromEvent(e){var r=rotRuler.getBoundingClientRect();var p=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));if(!rotHist){edPushHist();rotHist=true}rotApply(p*80-40)}
  rotRuler.addEventListener("pointerdown",function(e){e.preventDefault();rotDrag=true;try{rotRuler.setPointerCapture(e.pointerId)}catch(err){}rotFromEvent(e)});
  rotRuler.addEventListener("pointermove",function(e){if(rotDrag)rotFromEvent(e)});
  var rotEnd=function(){if(!rotDrag)return;rotDrag=false;save()};
  rotRuler.addEventListener("pointerup",rotEnd);rotRuler.addEventListener("pointercancel",rotEnd);
  rotRuler.addEventListener("keydown",function(e){var dd=null;if(e.key==="ArrowRight"||e.key==="ArrowUp")dd=(+c.rotation||0)+1;else if(e.key==="ArrowLeft"||e.key==="ArrowDown")dd=(+c.rotation||0)-1;else if(e.key==="Home")dd=0;else return;e.preventDefault();if(!rotHist){edPushHist();rotHist=true}rotApply(dd);save()});
  rotApply(c.rotation||0);
  /* Aspect ratio presets */
  var aspLbl=document.createElement("div");aspLbl.className="edCropSecLbl";aspLbl.style.marginTop="10px";aspLbl.textContent="Aspect ratio";cBody.appendChild(aspLbl);
  var aspRow=document.createElement("div");aspRow.className="edCropAspRow";
  [["custom","Custom",null],["9:16","9:16",9/16],["16:9","16:9",16/9],["1:1","1:1",1],["4:3","4:3",4/3],["2:1","2:1",2],["5.8:1","5.8:1",5.8],["2.35:1","2.35:1",2.35],["3:4","3:4",3/4],["1.85:1","1.85:1",1.85]].forEach(function(ap){
    var key=ap[0],ratio=ap[2];
    var b=document.createElement("button");b.type="button";b.className="edCropAspBtn"+((c.cropAspect||"custom")===key?" on":"");
    var ico=document.createElement("span");ico.className="edCropAspIco";
    if(ratio==null){ico.innerHTML=icon("crop",18)}
    else{
      var iw,ih;
      if(ratio>=1){iw=22;ih=Math.max(3,Math.round(22/ratio))}else{ih=22;iw=Math.max(3,Math.round(22*ratio))}
      ico.innerHTML='<svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true"><rect x="'+((26-iw)/2)+'" y="'+((26-ih)/2)+'" width="'+iw+'" height="'+ih+'" rx="1.5" fill="none" stroke="currentColor" stroke-width="1.6"/></svg>';
    }
    var lb2=document.createElement("span");lb2.className="edCropAspLbl";lb2.textContent=ap[1];
    b.appendChild(ico);b.appendChild(lb2);
    b.onclick=function(){
      edPushHist();
      if(ratio==null){c.cropAspect="custom"}
      else{
        var stg=document.getElementById("edStage");
        var boxA=(stg&&stg.clientWidth>10&&stg.clientHeight>10)?stg.clientWidth/stg.clientHeight:16/9;
        var kw,kh;
        if(ratio>=boxA){kw=100;kh=Math.round(100*boxA/ratio*10)/10}else{kh=100;kw=Math.round(100*ratio/boxA*10)/10}
        c.cropL=c.cropR=Math.round((100-kw)/2*10)/10;c.cropT=c.cropB=Math.round((100-kh)/2*10)/10;c.cropAspect=key;
      }
      save();paintStage();renderToolOverlay();
    };
    aspRow.appendChild(b);
  });
  cBody.appendChild(aspRow);
  panel.appendChild(cBody);
  var resetBtn=document.createElement("button");resetBtn.type="button";resetBtn.className="edCropReset";resetBtn.innerHTML=icon("regen",12)+"<span>Reset</span>";
  resetBtn.onclick=function(){edPushHist();c.cropL=0;c.cropT=0;c.cropR=0;c.cropB=0;c.cropAspect="custom";c.rotation=0;save();paintStage();renderToolOverlay();toast("Crop reset")};
  panel.appendChild(resetBtn);
  body.appendChild(panel);paintCropGuide();return;
}
if(edActiveSub==="animation"||edActiveSub==="replace"||edActiveSub==="quality"||edActiveSub==="freeze"||edActiveSub==="reverse"||edActiveSub==="mask"||edActiveSub==="link_clip"){
var ph=document.createElement("div");ph.className="empty";ph.style.padding="16px";
var lbl={animation:"Animation",crop:"Crop",replace:"Replace",quality:"Video quality",freeze:"Freeze",reverse:"Reverse",mask:"Mask",link_clip:"Link"}[edActiveSub]||edActiveSub;
ph.innerHTML="<b>"+esc(lbl)+"</b> — send the reference screenshot for this tab and I will build it to match.";
body.appendChild(ph);return;
}
}
function addLayerFromMedia(mid,at){
  var p=active();if(!p)return null;
  var m=null;(p.media||[]).forEach(function(x){if(x.id===mid)m=x});
  if(!m)return null;
  var kind=m.kind==="link"?"video":(m.kind||"video");
  var E=ed();
  var defDur=(at&&at.dur!=null)?at.dur:(m.dur||(kind==="video"?5:3));
  var directSrc=(m.dataUrl&&m.dataUrl.indexOf("blob:")!==0)?m.dataUrl:(m.url||"");
  var tgtTrack=(at&&at.track)?at.track:((kind==="video"||kind==="image")?"V1":undefined);
  var c={id:uid(),kind:kind,track:tgtTrack,mediaId:m.id,src:directSrc,thumbUrl:m.thumbUrl||"",frames:(m.frames||[]).slice(0,6),name:m.name||kind,start:at&&at.start!=null?at.start:edPlay.t,dur:defDur,mediaOffset:0,x:at&&at.x!=null?at.x:50,y:at&&at.y!=null?at.y:50,text:"",scale:100};
  c.start=freeSpotOnLane(E.clips,laneIdForClip(c),c.start,c.dur,c.id);
  if(defDur>25&&edPxSec*defDur>900){edPxSec=Math.max(2,Math.min(edPxSec,Math.round(520/Math.min(defDur,300))))}
  E.clips.push(normLayer(c));edPushHist();E.sel=c.id;edActiveLane=laneIdForClip(c);p.updated=now();save();renderEditor();toast("Layer added to "+(c.track==="overlay"?"Overlay":(c.track==="V1"?"Cover":(c.track||kind))));return c;
}
document.getElementById("edFileInputEl").addEventListener("change",function(){
  var p=active();if(!p)return;
  var fs=this.files;if(!fs||!fs.length)return;
  var targetTrk=edUploadTargetTrack||"V1";
  Array.prototype.forEach.call(fs,function(f){
    if(f.size>MAX_MEDIA_BYTES){toast("File too large (max 1 GB): "+(f.name||"file"));return}
    var k=detectMediaKind(f,"video");
    if(k==="document")k="video";
    var mid=uid();
    var blobUrl="";
    try{blobUrl=URL.createObjectURL(f);MEDIA_URLS[mid]=blobUrl}catch(e){}
    MediaDB.put(mid,f);
    toast("Importing "+(f.name||k)+" ("+fmtBytes(f.size)+")…");
    probeMediaMeta(blobUrl,k).then(function(meta){
      var m={id:mid,kind:k,name:f.name||k,size:f.size||0,mime:f.type||guessMime(f.name,k),thumbUrl:meta.thumbUrl||"",dur:meta.dur||(k==="video"?5:3),frames:(meta.frames||[]).slice(0,6)};
      p.media.unshift(m);p.updated=now();save();
      addLayerFromMedia(m.id,{x:50,y:50,start:edPlay.t,dur:m.dur,track:(k==="image"||k==="video")?targetTrk:undefined});
      if(meta.unsupported)toast("Imported (preview codec unsupported in browser — MP4/WebM recommended)");
    });
  });
});
function startPlayback(){
  if(edPlay.playing)return;
  var total=edTotal();
  if(edPlay.t>=total-0.02)edPlay.t=0;
  edPlay.playing=true;paintPlayBtn();edPlay.lastTs=performance.now();
  var tNow=edPlay.t;
  edLayers().forEach(function(c){
    if(c.visible===false)return;
    var s=+c.start||0,e=s+(+c.dur||0);
    if(!(tNow>=s&&tNow<e))return;
    var m=edElMap[c.id];
    if(m&&m.media&&(m.media.tagName==="VIDEO"||m.media.tagName==="AUDIO")){
      var el=m.media,rate=Math.max(0.1,Math.min(100,+c.speed||1));
      var want=(+c.mediaOffset||0)+Math.max(0,(tNow-s)*rate);
      if(isFinite(el.duration)&&el.duration>0)want=Math.min(want,Math.max(0,el.duration-0.02));
      try{el.muted=false;el.playbackRate=rate;el.preservesPitch=!c.pitch;el.mozPreservesPitch=el.webkitPreservesPitch=!c.pitch}catch(err){}
      if(el.readyState>=1&&!el.seeking&&Math.abs((el.currentTime||0)-want)>0.08){
        el._edLastSeekAt=performance.now();
        try{el.currentTime=want}catch(err){}
      }
      el._edLastPlayAt=performance.now();
      try{
        var p0=el.play();
        if(p0&&p0.catch){p0.catch(function(err){if(err&&err.name==="NotAllowedError"){try{el.muted=true;el.play().catch(function(){})}catch(e2){}}})}
      }catch(err){}
    }
  });
  paintStage();paintPlayhead();updateTimeEl();
  var tick=function(ts){
    if(!edPlay.playing)return;
    var dt=Math.min(0.08,(ts-edPlay.lastTs)/1000);
    edPlay.lastTs=ts;
    var tot=edTotal(),tCur=edPlay.t,nxt=tCur+dt;
    var activeVid=null,activeClip=null,vidWaiting=false;
    var ls=edVisualLayersSorted();
    for(var i=ls.length-1;i>=0;i--){
      var c=ls[i];
      if(c.kind==="video"&&c.visible!==false&&tCur>=(+c.start||0)&&tCur<(+c.start||0)+(+c.dur||0)){
        var m=edElMap[c.id];
        if(m&&m.media&&m.media.tagName==="VIDEO"&&!m.media.error){
          var vv=m.media,maxV=(isFinite(vv.duration)&&vv.duration>0)?vv.duration:1e9;
          if(!vv.ended&&((vv.currentTime||0)<maxV-0.05)){
            activeVid=vv;activeClip=c;
            if(vv.seeking||vv.readyState<3)vidWaiting=true;
            break;
          }
        }
      }
    }
    if(activeVid&&activeClip){
      var r=Math.max(0.1,Math.min(100,+activeClip.speed||1));
      if(!activeVid.paused&&!activeVid.seeking&&activeVid.readyState>=3&&(ts-(activeVid._edLastSeekAt||0))>200){
        var vidT=(+activeClip.start||0)+((activeVid.currentTime||0)-(+activeClip.mediaOffset||0))/r;
        if(vidT>=tCur-0.05&&vidT<=(+activeClip.start||0)+(+activeClip.dur||0)+0.05)nxt=vidT;
      }else if(vidWaiting){
        nxt=tCur;
      }
    }
    if(nxt>=tot){edSeek(tot,true);edStop();return}
    edPlay.t=nxt;
    paintStage();paintPlayhead();updateTimeEl();
    /* don't yank the scroll while the user is actively scrubbing — time follows their scroll */
    if(ts-edLastUserScrollTs>250)edFollowPlayhead();
    edPlay.raf=requestAnimationFrame(tick);
  };
  edPlay.raf=requestAnimationFrame(tick);
}
document.getElementById("edPlayBtn").onclick=function(){
  if(edPlay.playing){edStop();return}
  startPlayback();
};
async function edRenderWebM(resScale,fps,onProgress,cancelRef){
  var p=active();if(!p)throw new Error("No active project.");
  var asp=ED_ASPECTS[edAspect()]||ED_ASPECTS["16:9"];
  var W=Math.round(asp.rw*(resScale||1)),H=Math.round(asp.rh*(resScale||1));
  var total=edTotal();
  var cv=document.createElement("canvas");cv.width=W;cv.height=H;
  var ctx=cv.getContext("2d");
  var layers=edLayers();
  var visOrder=edVisualLayersSorted();
  var loaded={};
  await Promise.all(layers.map(function(c){
    return new Promise(function(resolve){
      var cSrc=clipSrc(c);
      if((c.kind==="image"||c.kind==="overlay")&&cSrc){
        var im=new Image();if(cSrc.indexOf("http")===0)im.crossOrigin="anonymous";
        im.onload=function(){loaded[c.id]={type:"img",el:im,w:im.naturalWidth||W,h:im.naturalHeight||H};resolve()};
        im.onerror=function(){resolve()};im.src=cSrc;
      }else if(c.kind==="video"&&cSrc){
        var v=document.createElement("video");v.muted=true;v.playsInline=true;v.preload="auto";
        if(cSrc.indexOf("http")===0)v.crossOrigin="anonymous";
        v.onloadeddata=function(){loaded[c.id]={type:"vid",el:v,w:v.videoWidth||W,h:v.videoHeight||H};resolve()};
        v.onerror=function(){resolve()};v.src=cSrc;setTimeout(resolve,6000);
      }else if(c.kind==="audio"&&cSrc){
        var m=clipMedia(c);
        if(m&&m.size>30*1024*1024){
          var au=document.createElement("audio");au.preload="auto";au.src=cSrc;
          au.oncanplay=function(){loaded[c.id]={type:"audEl",el:au};resolve()};
          au.onerror=function(){resolve()};setTimeout(resolve,4000);
        }else{resolve()}
      }else{resolve()}
    });
  }));
  var stream=cv.captureStream(fps||30);
  var ac=null,dest=null,liveAudioNodes=[];
  try{
    var Ctx=window.AudioContext||window.webkitAudioContext;
    if(Ctx){
      ac=new Ctx();if(ac.state==="suspended"){try{await ac.resume()}catch(e){}}dest=ac.createMediaStreamDestination();
      var audioClips=layers.filter(function(c){return(c.kind==="audio"||c.kind==="video")&&clipSrc(c)&&c.visible!==false});
      await Promise.all(audioClips.map(function(c){
        var aSrc=clipSrc(c),m=clipMedia(c),asset=loaded[c.id];
        if(c.kind==="video"||(m&&m.size>30*1024*1024)){
          if(asset&&asset.el){
            try{
              asset.el.muted=false;
              var msrc=ac.createMediaElementSource(asset.el);
              var gn=ac.createGain();gn.gain.value=0;
              msrc.connect(gn);gn.connect(dest);
              asset.gain=gn;
              liveAudioNodes.push({clip:c,asset:asset});
            }catch(e){}
          }
          return Promise.resolve();
        }
        return fetch(aSrc).then(function(r){return r.arrayBuffer()}).then(function(ab){return ac.decodeAudioData(ab)}).then(function(buf){
          var src=ac.createBufferSource();src.buffer=buf;
          var rate=Math.max(0.1,Math.min(100,+c.speed||1));
          src.playbackRate.value=rate;
          var gn=ac.createGain();
          var baseVol=Math.max(0,Math.min(1,(c.volume==null?100:+c.volume)/100));
          var t0=ac.currentTime+Math.max(0,+c.start||0),dur=Math.max(0.1,+c.dur||3),t1=t0+dur;
          var fi=Math.min(dur/2,Math.max(0,+c.fadeIn||0)),fo=Math.min(dur/2,Math.max(0,+c.fadeOut||0));
          if(fi>0){gn.gain.setValueAtTime(0,t0);gn.gain.linearRampToValueAtTime(baseVol,t0+fi)}
          else{gn.gain.setValueAtTime(baseVol,t0)}
          if(fo>0){gn.gain.setValueAtTime(baseVol,Math.max(t0+fi,t1-fo));gn.gain.linearRampToValueAtTime(0,t1)}
          src.connect(gn);gn.connect(dest);
          src.start(t0,+c.mediaOffset||0,dur*rate);
        }).catch(function(){});
      }));
      dest.stream.getAudioTracks().forEach(function(tr){stream.addTrack(tr)});
    }
  }catch(e){}
  var mime=MediaRecorder.isTypeSupported("video/webm;codecs=vp9,opus")?"video/webm;codecs=vp9,opus":(MediaRecorder.isTypeSupported("video/webm")?"video/webm":"");
  var rec=mime?new MediaRecorder(stream,{mimeType:mime,videoBitsPerSecond:4500000}):new MediaRecorder(stream);
  var chunks=[];
  rec.ondataavailable=function(e){if(e.data&&e.data.size>0)chunks.push(e.data)};
  var doneP=new Promise(function(resolve){rec.onstop=function(){resolve(new Blob(chunks,{type:mime||"video/webm"}))}});
  rec.start(250);
  var edNoisePat=null;
  try{var edNoiseCv=document.createElement("canvas");edNoiseCv.width=edNoiseCv.height=160;var edNctx=edNoiseCv.getContext("2d");var edImgd=edNctx.createImageData(160,160);for(var edNi=0;edNi<edImgd.data.length;edNi+=4){var edNv=105+Math.floor(Math.random()*95);edImgd.data[edNi]=edNv;edImgd.data[edNi+1]=edNv;edImgd.data[edNi+2]=edNv;edImgd.data[edNi+3]=255}edNctx.putImageData(edImgd,0,0);edNoisePat=ctx.createPattern(edNoiseCv,"repeat")}catch(e){edNoisePat=null}
  var startWall=performance.now();
  while(!cancelRef.cancelled){
    var t=(performance.now()-startWall)/1000;
    if(t>=total)break;
    for(var ai=0;ai<liveAudioNodes.length;ai++){
      var ln=liveAudioNodes[ai],aclip=ln.clip,aasset=ln.asset;
      var activeNow=aclip.visible!==false&&t>=(+aclip.start||0)&&t<(+aclip.start||0)+(+aclip.dur||0);
      var baseVol=Math.max(0,Math.min(1,(aclip.volume==null?100:+aclip.volume)/100));
      if(aasset.gain)aasset.gain.gain.value=activeNow?baseVol*layerFadeMul(aclip,t):0;
      if(aasset.type==="audEl"){
        if(activeNow){
          var arate=Math.max(0.1,Math.min(100,+aclip.speed||1));
          try{aasset.el.playbackRate=arate}catch(e){}
          var awant=(+aclip.mediaOffset||0)+Math.max(0,(t-(+aclip.start||0))*arate);
          if(aasset.el.readyState>=1&&!aasset.el.seeking&&Math.abs((aasset.el.currentTime||0)-awant)>0.35){try{aasset.el.currentTime=awant}catch(e){}}
          if(aasset.el.paused){try{aasset.el.play().catch(function(){})}catch(e){}}
        }else if(!aasset.el.paused){try{aasset.el.pause()}catch(e){}}
      }
    }
    ctx.save();
    ctx.fillStyle="#000";ctx.fillRect(0,0,W,H);
    var globalFx=[];
    layers.forEach(function(c){if((c.kind==="effect"||c.kind==="filter")&&c.visible!==false&&t>=(+c.start||0)&&t<(+c.start||0)+(+c.dur||0)){var f=buildClipFilter(c);if(f)globalFx.push(f)}});
    ctx.filter=globalFx.join(" ")||"none";
    for(var i=0;i<visOrder.length;i++){
      var c=visOrder[i];
      if(c.kind==="audio"||c.visible===false)continue;
      if(!(t>=(+c.start||0)&&t<(+c.start||0)+(+c.dur||0))){
        var offAsset=loaded[c.id];
        if(offAsset&&offAsset.type==="vid"&&offAsset.el&&!offAsset.el.paused){try{offAsset.el.pause()}catch(e){}}
        continue;
      }
      var alpha=((c.opacity==null?100:+c.opacity)/100)*layerFadeMul(c,t);
      if(alpha<=0)continue;
      ctx.save();
      ctx.globalAlpha=alpha;
      var cx=(+c.x/100)*W,cy=(+c.y/100)*H,sc=(+c.scale||100)/100;
      ctx.translate(cx,cy);
      ctx.rotate((+c.rotation||0)*Math.PI/180);
      ctx.scale(c.flipH?-1:1,c.flipV?-1:1);
      var fxA=fxAnimAt(c,t,W);ctx.translate(fxA.dx,fxA.dy);ctx.scale(fxA.sc,fxA.sc);
      var lf=buildClipFilter(c);
      if(lf||globalFx.length||fxA.fl)ctx.filter=(globalFx.concat(lf?[lf]:[],fxA.fl?[fxA.fl]:[])).join(" ")||"none";
      if(c.kind==="text"){
        var fsz=Math.round((+c.fontSize||28)*(W/640));
        ctx.font="900 "+fsz+"px Inter,system-ui,sans-serif";
        ctx.textAlign=c.textAlign||"center";ctx.textBaseline="middle";
        var lines=String(c.text||"").split("\n"),lh=fsz*1.25;
        var maxW=0;lines.forEach(function(ln){var w2=ctx.measureText(ln).width;if(w2>maxW)maxW=w2});
        var boxW=maxW+fsz*0.9,boxH=lines.length*lh+fsz*0.4;
        if(c.textBg){ctx.fillStyle=c.textBg;ctx.beginPath();if(ctx.roundRect)ctx.roundRect(-boxW/2,-boxH/2,boxW,boxH,10);else ctx.rect(-boxW/2,-boxH/2,boxW,boxH);ctx.fill()}
        if(c.textShadow){ctx.shadowColor="rgba(0,0,0,.85)";ctx.shadowBlur=10;ctx.shadowOffsetY=2}
        ctx.fillStyle=c.color||"#ffffff";
        var xOff=c.textAlign==="left"?-maxW/2:(c.textAlign==="right"?maxW/2:0);
        lines.forEach(function(ln,li){ctx.fillText(ln,xOff,(li-(lines.length-1)/2)*lh)});
      }else{
        var asset=loaded[c.id];
        if(asset&&asset.el){
          if(asset.type==="vid"){
            var rate=Math.max(0.1,Math.min(100,+c.speed||1));
            try{asset.el.playbackRate=rate}catch(e){}
            var want=(+c.mediaOffset||0)+Math.max(0,(t-(+c.start||0))*rate);
            if(asset.el.readyState>=1&&!asset.el.seeking&&Math.abs((asset.el.currentTime||0)-want)>0.25){try{asset.el.currentTime=want}catch(e){}}
            if(asset.el.paused){try{asset.el.play().catch(function(){})}catch(e){}}
          }
          var maxBoxW=W*sc,maxBoxH=H*sc;
          var r0=Math.min(maxBoxW/asset.w,maxBoxH/asset.h);
          var dw=asset.w*r0,dh=asset.h*r0;
          try{
            var iL=Math.max(0,Math.min(92,+c.cropL||0)),iT=Math.max(0,Math.min(92,+c.cropT||0)),iR=Math.max(0,Math.min(92,+c.cropR||0)),iB=Math.max(0,Math.min(92,+c.cropB||0));
            if(iL||iT||iR||iB){ctx.save();ctx.beginPath();ctx.rect(-maxBoxW/2+maxBoxW*iL/100,-maxBoxH/2+maxBoxH*iT/100,maxBoxW*(100-iL-iR)/100,maxBoxH*(100-iT-iB)/100);ctx.clip()}
            ctx.drawImage(asset.el,-dw/2,-dh/2,dw,dh);
            if(cropKindOk(c)){
              var vvE=+c.vignette||0;
              if(vvE){
                var vaE=Math.min(1,Math.abs(vvE)/100);
                var rgE=ctx.createRadialGradient(0,0,Math.min(dw,dh)*0.32,0,0,Math.max(dw,dh)*0.72);
                if(vvE>0){rgE.addColorStop(0,"rgba(0,0,0,0)");rgE.addColorStop(1,"rgba(0,0,0,"+(0.85*vaE).toFixed(2)+")")}
                else{rgE.addColorStop(0,"rgba(255,255,255,0)");rgE.addColorStop(1,"rgba(255,255,255,"+(0.7*vaE).toFixed(2)+")")}
                ctx.fillStyle=rgE;ctx.fillRect(-dw/2,-dh/2,dw,dh);
              }
              var ggE=+c.grainAdj||0;
              if(ggE&&edNoisePat){ctx.save();ctx.globalAlpha=Math.abs(ggE)/100*0.5;ctx.globalCompositeOperation="overlay";ctx.fillStyle=edNoisePat;ctx.fillRect(-dw/2,-dh/2,dw,dh);ctx.restore()}
            }
            if(iL||iT||iR||iB)ctx.restore();
          }catch(e){}
        }
      }
      ctx.restore();
    }
    ctx.restore();
    if(onProgress)onProgress(Math.min(99,Math.round((t/total)*100)));
    await new Promise(function(r){setTimeout(r,Math.max(16,Math.round(1000/(fps||30))))});
  }
  try{rec.stop()}catch(e){}
  if(ac){try{ac.close()}catch(e){}}
  Object.keys(loaded).forEach(function(k){if(loaded[k].type==="vid"||loaded[k].type==="audEl")unloadMediaEl(loaded[k].el)});
  if(cancelRef.cancelled)return null;
  if(onProgress)onProgress(100);
  return await doneP;
}
function openExportModal(){
  var p=active();if(!p)return;
  edStop();
  var cancelRef={cancelled:false};
  var w=document.createElement("div");
  var info=document.createElement("div");info.style.cssText="font-size:12.5px;color:var(--mut);margin-bottom:12px";
  info.textContent="Canvas "+edAspect()+" · "+edTotal().toFixed(1)+"s · "+edLayers().length+" layer(s)";
  w.appendChild(info);
  var grid=document.createElement("div");grid.style.cssText="display:grid;grid-template-columns:1fr 1fr;gap:10px";
  var qSel=document.createElement("select");qSel.className="inp";fillSelect(qSel,[["0.75","720p HD"],["1","1080p Full HD"]],"0.75");
  var fSel=document.createElement("select");fSel.className="inp";fillSelect(fSel,[["24","24 fps"],["30","30 fps"]],"30");
  grid.appendChild(field("Resolution",qSel));grid.appendChild(field("Frame rate",fSel));
  w.appendChild(grid);
  var progWrap=document.createElement("div");progWrap.className="hidden";
  progWrap.innerHTML='<div style="font-size:12px;font-weight:700" id="edExpLbl">Rendering video… 0%</div><div class="edExportProg"><i id="edExpBar"></i></div>';
  w.appendChild(progWrap);
  openModal({
    title:"Export Project",
    body:w,
    actions:[
      {label:"Cancel",onClick:function(){cancelRef.cancelled=true}},
      {label:"Export EDL (.json)",kind:"btn-ghost",icon:"file",onClick:function(){
        var blob=new Blob([JSON.stringify({project:p.name,aspect:edAspect(),exported:new Date().toISOString(),total:edTotal(),layers:edLayers()},null,2)],{type:"application/json"});
        var a=document.createElement("a");a.href=URL.createObjectURL(blob);a.download=(p.name||"project").replace(/[^\w-]+/g,"-")+".edl.json";a.click();
        setTimeout(function(){URL.revokeObjectURL(a.href)},2000);toast("EDL JSON exported");
      }},
      {label:"Render Video (.webm)",kind:"btn-primary",icon:"download",keep:true,onClick:async function(){
        if(typeof MediaRecorder==="undefined"){toast("MediaRecorder unsupported in this browser — use EDL export");return}
        progWrap.classList.remove("hidden");
        var lbl=progWrap.querySelector("#edExpLbl"),bar=progWrap.querySelector("#edExpBar");
        try{
          var blob=await edRenderWebM(+qSel.value||0.75,+fSel.value||30,function(pct){
            if(lbl)lbl.textContent="Rendering video… "+pct+"%";
            if(bar)bar.style.width=pct+"%";
          },cancelRef);
          if(blob&&!cancelRef.cancelled){
            var a=document.createElement("a");a.href=URL.createObjectURL(blob);a.download=(p.name||"project").replace(/[^\w-]+/g,"-")+".webm";a.click();
            setTimeout(function(){URL.revokeObjectURL(a.href)},4000);
            toast("Video exported (.webm)");closeModal();
          }
        }catch(e){toast("Export failed: "+(e&&e.message?e.message:"error"))}
      }}
    ]
  });
}
document.getElementById("edExportBtn").onclick=openExportModal;
document.getElementById("edZoomInBtn").onclick=function(){edZoomAt(edPxSec*1.28)};
document.getElementById("edZoomOutBtn").onclick=function(){edZoomAt(edPxSec/1.28)};
var zoomLblBtn=document.getElementById("edZoomLbl");
if(zoomLblBtn)zoomLblBtn.onclick=function(){edZoomAt(48)};
var edPanDidDrag=false;
(function edTlResizeWire(){if(window.__edTlResizeBound)return;window.__edTlResizeBound=true;window.addEventListener("resize",function(){try{if(edTlResizeT)clearTimeout(edTlResizeT)}catch(e){}edTlResizeT=setTimeout(function(){try{var p=document.getElementById("editorPaneEl");if(!p||p.classList.contains("hidden"))return;var s2=document.getElementById("edTlScroll");if(!s2||!s2.clientWidth)return;if(Math.abs(s2.clientWidth-edLastTlViewW)>2)renderTimeline()}catch(e){}},220)})})();
(function edTimelineZoomPanWire(){
  var sc=document.getElementById("edTlScroll");
  if(!sc||sc.dataset.zpBound)return;
  sc.dataset.zpBound="1";
  // Mouse wheel & trackpad pinch zoom (Ctrl/Meta/Alt + wheel anywhere, or wheel directly over ruler)
  sc.addEventListener("wheel",function(e){
    var onRuler=!!(e.target&&e.target.closest&&e.target.closest("#edRuler"));
    if(e.ctrlKey||e.metaKey||e.altKey||onRuler){
      e.preventDefault();
      var delta=e.deltaY;
      var factor=delta<0?Math.min(1.25,1+Math.abs(delta)*0.0045):Math.max(0.8,1/(1+Math.abs(delta)*0.0045));
      edZoomAt(edPxSec*factor,e.clientX);
      return;
    }
    // Shift+wheel pans horizontally smoothly
    if(e.shiftKey&&Math.abs(e.deltaY)>Math.abs(e.deltaX)){
      e.preventDefault();
      sc.scrollLeft+=e.deltaY;
    }
  },{passive:false});
  // Fixed playhead: scrolling the lanes IS the scrub — playhead stays pinned, time follows scroll
  sc.addEventListener("scroll",function(){
    /* Playhead is a fixed viewport overlay (see edLayoutPlayhead): it never moves on
       scroll — content slides underneath and time follows the true scroll position.
       Programmatic pins (follow/zoom) echo back as scroll events; skip the echo only
       when the position matches what we set, so a real user scroll is never swallowed.
       Half-pixel epsilon: vertical-only scrolls and subpixel jitter no-op. */
    if(edProgrammaticScroll){edProgrammaticScroll=false;if(Math.abs(sc.scrollLeft-edProgScrollX)<2)return}
    var scMax=Math.max(0,sc.scrollWidth-sc.clientWidth);
    var t=xToT(sc.scrollLeft+TIMELINE_PAD_L);
    t=Math.max(0,Math.min(edTotal(),t));
    if(scMax>4&&sc.scrollLeft>=scMax-2)t=edTotal();
    if(Math.abs(t-edPlay.t)*edPxSec>0.5){try{edLastUserScrollTs=performance.now()}catch(e){edLastUserScrollTs=Date.now()}edSeek(t,true,true)};
  });
  // Two-finger hand pinch-to-zoom on touch screens
  var pinchStartDist=0,pinchStartPx=48,pinchActive=false;
  var touchDist=function(t1,t2){return Math.hypot(t2.clientX-t1.clientX,t2.clientY-t1.clientY)};
  sc.addEventListener("touchstart",function(e){
    if(e.touches&&e.touches.length===2){
      pinchActive=true;
      pinchStartDist=Math.max(10,touchDist(e.touches[0],e.touches[1]));
      pinchStartPx=edPxSec;
      closeLaneQuickBar();
    }
  },{passive:true});
  sc.addEventListener("touchmove",function(e){
    if(pinchActive&&e.touches&&e.touches.length===2){
      e.preventDefault();
      var d=Math.max(10,touchDist(e.touches[0],e.touches[1]));
      var midX=(e.touches[0].clientX+e.touches[1].clientX)/2;
      edZoomAt(pinchStartPx*(d/pinchStartDist),midX);
    }
  },{passive:false});
  sc.addEventListener("touchend",function(e){
    if(!e.touches||e.touches.length<2)pinchActive=false;
  },{passive:true});
  sc.addEventListener("touchcancel",function(){pinchActive=false},{passive:true});
  // Hand drag-to-pan on empty timeline background or middle mouse button
  sc.addEventListener("pointerdown",function(e){
    if(e.pointerType==="touch")return;
    var isMid=e.button===1;
    var onEmpty=e.button===0&&e.target&&(e.target.classList.contains("edLane")||e.target.classList.contains("edLaneAddRow")||e.target.id==="edLanes"||e.target.id==="edTlScroll");
    if(!isMid&&!onEmpty)return;
    if(isMid)e.preventDefault();
    var sx=e.clientX,sy=e.clientY,sl=sc.scrollLeft,st=sc.scrollTop,moved=false;
    var mv=function(e2){
      var dx=e2.clientX-sx,dy=e2.clientY-sy;
      if(!moved&&Math.abs(dx)+Math.abs(dy)>5){moved=true;sc.classList.add("panning");closeLaneQuickBar()}
      if(moved){sc.scrollLeft=sl-dx;sc.scrollTop=st-dy}
    };
    var up=function(){
      window.removeEventListener("pointermove",mv);
      window.removeEventListener("pointerup",up);
      window.removeEventListener("pointercancel",up);
      sc.classList.remove("panning");
      if(moved){edPanDidDrag=true;setTimeout(function(){edPanDidDrag=false},120)}
    };
    window.addEventListener("pointermove",mv);
    window.addEventListener("pointerup",up);
    window.addEventListener("pointercancel",up);
  });
  // Delegated click fallback on #edLanes so clicking any clip on any layer ALWAYS selects it reliably
  var lanesEl=document.getElementById("edLanes");
  if(lanesEl){
    lanesEl.addEventListener("click",function(ev){
      var blk=ev.target&&ev.target.closest?ev.target.closest(".edBlock"):null;
      if(!blk||edPanDidDrag)return;
      var id=blk.dataset.lid;
      if(!id)return;
      var E=ed(),c=null;
      edLayers().forEach(function(x){if(x.id===id)c=x});
      if(!c)return;
      var clipLane=laneIdForClip(c);
      var changed=E.sel!==id||edActiveLane!==clipLane;
      if(changed){
        E.sel=id;
        edSetActiveLane(clipLane,true);
        save();markSel();renderTimeline();
        if(edActiveSub)renderToolOverlay();
      }
    });
  }
})();
(function edRulerScrubWire(){
  var ruler=document.getElementById("edRuler");
  if(!ruler||ruler.dataset.scrubBound)return;
  ruler.dataset.scrubBound="1";
  ruler.addEventListener("pointerdown",function(e){
    if(e.button!=null&&e.button!==0&&e.pointerType==="mouse")return;
    closeLaneQuickBar();
    e.preventDefault();
    try{ruler.setPointerCapture(e.pointerId)}catch(_){}
    var wasPlaying=edPlay.playing;
    if(wasPlaying)edStop();
    edScrubbing=true;
    var phEl=document.getElementById("edPlayheadEl");
    if(phEl)phEl.classList.add("scrubbing");
    try{edLastUserScrollTs=performance.now()}catch(_e){try{edLastUserScrollTs=Date.now()}catch(_e2){}}
    seekFromRect(e.clientX,ruler);
    var scrubStartT=edPlay.t,scrubStartX=e.clientX;
    var mv=function(e2){try{edLastUserScrollTs=performance.now()}catch(_e){}edSeek(scrubStartT+(e2.clientX-scrubStartX)/edPxSec,true)};
    var up=function(){
      window.removeEventListener("pointermove",mv);
      window.removeEventListener("pointerup",up);
      window.removeEventListener("pointercancel",up);
      edScrubbing=false;
      if(phEl)phEl.classList.remove("scrubbing");
      edSeek(edPlay.t,true);
      if(wasPlaying)startPlayback();
    };
    window.addEventListener("pointermove",mv);
    window.addEventListener("pointerup",up);
    window.addEventListener("pointercancel",up);
  });
})();
(function edBindOnce(){var st=document.getElementById("edStage");if(st&&!st.dataset.bound){st.dataset.bound="1";st.addEventListener("dragover",function(e){e.preventDefault();e.dataTransfer.dropEffect="copy"});st.addEventListener("drop",function(e){e.preventDefault();var mid=e.dataTransfer.getData("text/edmedia");if(!mid)return;var r=st.getBoundingClientRect();addLayerFromMedia(mid,{x:Math.round((e.clientX-r.left)/r.width*100),y:Math.round((e.clientY-r.top)/r.height*100),start:edPlay.t})});var wrap=document.getElementById("edStageWrap");if(wrap&&!wrap.dataset.bound){wrap.dataset.bound="1";wrap.addEventListener("pointerdown",function(e){if(e.target.id==="edStage"||e.target.id==="edStageWrap"||e.target.id==="edStageHint"){var E=ed();if(E.sel){E.sel=null;save();markSel();renderTimeline();if(edActiveSub)renderToolOverlay()}}})}}if(!window.__edRO&&window.ResizeObserver&&document.getElementById("edStageWrap")){window.__edRO=new ResizeObserver(function(){sizeStage();paintStage()});window.__edRO.observe(document.getElementById("edStageWrap"))}})();
window.__ed={addLayerFromMedia:addLayerFromMedia,seek:edSeek,layers:edLayers,total:edTotal,play:function(){document.getElementById("edPlayBtn").click()},getT:function(){return edPlay.t},px:function(){return edPxSec},follow:edFollowPlayhead,zoom:edZoomAt,render:renderTimeline};
(function edTlWire(){var on=function(id,fn){var b=document.getElementById(id);if(b)b.onclick=fn};on("edSplitBtn",edSplitSel);on("edUndoBtn",edUndo);on("edRedoBtn",edRedo);on("wsExportBtn",edExport);on("edQuickAddBtn",function(){var lid=edLaneAcceptsPlus(edActiveLane)?edActiveLane:"V1";if(lid!==edActiveLane)edSetActiveLane(lid,true);triggerAddForLane(lid)});on("edCoverAddBtn",function(){var lid=(edLaneAcceptsPlus(edActiveLane)&&edActiveLane!=="A1"&&edActiveLane!=="T1"&&edActiveLane!=="OV")?edActiveLane:"V1";edSetActiveLane(lid,true);triggerAddForLane(lid)});on("edBarBackBtn",function(){edActiveTool=null;closeToolOverlay()});on("edOverlayCloseBtn",function(){closeToolOverlay()});on("edSafeBtn",function(){edSafeOn=!edSafeOn;var s=document.getElementById("edSafeEl");if(s)s.classList.toggle("hidden",!edSafeOn);var b2=document.getElementById("edSafeBtn");if(b2)b2.textContent="Safe Area: "+(edSafeOn?"On":"Off")});document.addEventListener("keydown",function(e){var a=document.activeElement;if(a&&(a.tagName==="INPUT"||a.tagName==="TEXTAREA"||a.isContentEditable))return;var t=e.target;if(t&&(t.tagName==="INPUT"||t.tagName==="TEXTAREA"||t.isContentEditable))return;if(!active())return;var edp=document.getElementById("editorPaneEl");if(edp&&edp.classList.contains("hidden"))return;if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==="z"){e.preventDefault();if(e.shiftKey)edRedo();else edUndo()}else if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==="y"){e.preventDefault();edRedo()}else if(!e.ctrlKey&&!e.metaKey&&!e.altKey&&e.key.toLowerCase()==="s"){e.preventDefault();edSplitSel()}else if((e.key==="Delete"||e.key==="Backspace")&&edSel()){e.preventDefault();edDeleteSel()}})})();
/* ================= SHARED CLIP MASK HELPER ================= */
function clipMaskStyle(mask){
  if(!mask||mask==="none")return{clipPath:"",vignette:false,extraFilter:""};
  if(mask==="circle")return{clipPath:"circle(42% at 50% 50%)",vignette:false,extraFilter:""};
  if(mask==="split")return{clipPath:"inset(0 22% 0 22%)",vignette:false,extraFilter:""};
  if(mask==="filmstrip")return{clipPath:"inset(13% 0 13% 0)",vignette:false,extraFilter:""};
  if(mask==="diagonal")return{clipPath:"polygon(8% 0, 100% 0, 92% 100%, 0 100%)",vignette:false,extraFilter:""};
  if(mask==="diamond")return{clipPath:"polygon(50% 4%, 96% 50%, 50% 96%, 4% 50%)",vignette:false,extraFilter:""};
  if(mask==="vignette")return{clipPath:"",vignette:true,extraFilter:" contrast(1.06)"};
  return{clipPath:"",vignette:false,extraFilter:""};
}

/* ================= DEEP DOCS HUB CONTROLLER ================= */
var docsBound=false,docsActiveTab="all";
function filterDocsHub(){
  var qEl=document.getElementById("docsSearchInp");
  var q=(qEl?qEl.value:"").trim().toLowerCase();
  document.querySelectorAll("#docsPage .docSection").forEach(function(sec){
    var key=sec.getAttribute("data-doc-sec")||"";
    var tabOk=(docsActiveTab==="all"||key===docsActiveTab);
    if(!tabOk){sec.classList.add("hidden");return}
    if(!q){
      sec.classList.remove("hidden");
      sec.querySelectorAll(".docCard, tbody tr").forEach(function(it){it.classList.remove("hidden")});
      return;
    }
    var anyMatch=false;
    sec.querySelectorAll(".docCard").forEach(function(card){
      var hit=(card.textContent||"").toLowerCase().indexOf(q)>=0;
      card.classList.toggle("hidden",!hit);
      if(hit)anyMatch=true;
    });
    sec.querySelectorAll("tbody tr").forEach(function(tr){
      var hit=(tr.textContent||"").toLowerCase().indexOf(q)>=0;
      tr.classList.toggle("hidden",!hit);
      if(hit)anyMatch=true;
    });
    if((sec.querySelector(".docSecTitle")&&sec.querySelector(".docSecTitle").textContent.toLowerCase().indexOf(q)>=0))anyMatch=true;
    sec.classList.toggle("hidden",!anyMatch);
  });
}
function initDocsHub(){
  if(!docsBound){
    docsBound=true;
    var qEl=document.getElementById("docsSearchInp");
    if(qEl)qEl.addEventListener("input",filterDocsHub);
    var tabs=document.getElementById("docsTabsEl");
    if(tabs){
      tabs.addEventListener("click",function(e){
        var b=e.target&&e.target.closest?e.target.closest(".docTab"):null;
        if(!b)return;
        docsActiveTab=b.getAttribute("data-doc-tab")||"all";
        tabs.querySelectorAll(".docTab").forEach(function(el){el.classList.toggle("active",el===b)});
        filterDocsHub();
      });
    }
    var bClip=document.getElementById("docLaunchClipperBtn");if(bClip)bClip.onclick=clipperFlow;
    var bVid=document.getElementById("docLaunchVideoBtn");if(bVid)bVid.onclick=openVideoGeneratorModal;
    var bPos=document.getElementById("docLaunchPosterBtn");if(bPos)bPos.onclick=posterFlow;
    var bCap=document.getElementById("docLaunchCapBtn");if(bCap)bCap.onclick=captionFlow;
  }
  filterDocsHub();
}

/* ================= FULL-PAGE AI CLIPPER STUDIO (CapCut-Style) ================= */
var CL={
  bound:false,
  stage:"setup", // setup | analyzing | editor
  stylePreset:"customize",
  durationPref:"1min+",
  editStyle:"Chronological",
  aspect:"Auto",
  autoArrange:true,
  features:{masks:true,transitions:true,effects:true,speeds:true,beatsync:true},
  sources:[], // {id,name,kind:'video'|'image',duration,url,blob,thumbUrl,frames:[]}
  music:null, // {id,name,duration,url,blob}
  clips:[],   // {id,sourceId,title,trimStart,trimEnd,mask,transition,fx,speed,scale,reason}
  selIdx:0,
  directorNote:"",
  resolvedAspect:"16:9",
  drawerOpen:true,
  dirty:false,
  playing:false,
  playTime:0,
  raf:0,
  lastTs:0,
  activeClipIdx:-1,
  hist:[],
  histIdx:-1,
  analyzeTimer:0,
  analyzeAbort:false,
  exporting:false
};

function clipperFlow(){showAppPage("clipper")}

function clipStopPlayback(){
  CL.playing=false;
  if(CL.raf){cancelAnimationFrame(CL.raf);CL.raf=0}
  CL.lastTs=0;
  var v=document.getElementById("clStageVideo");
  var a=document.getElementById("clStageAudio");
  var y=document.getElementById("clStageYt");
  if(v){try{v.pause()}catch(e){}}
  if(a){try{a.pause()}catch(e){}}
  if(y&&y.dataset.ytKey){
    var stopSrc=y.dataset.ytPausedUrl||"";
    if(stopSrc&&y.src!==stopSrc)y.src=stopSrc;
    y.dataset.ytPlaying="0";
  }
  clPaintPlayIcons();
}

function clFmtMMSS(sec){
  sec=Math.max(0,+sec||0);
  var m=Math.floor(sec/60),s=Math.floor(sec%60);
  return (m<10?"0"+m:""+m)+":"+(s<10?"0"+s:""+s);
}
function clFmtTenth(sec){
  sec=Math.max(0,+sec||0);
  var m=Math.floor(sec/60),s=(sec%60).toFixed(1);
  return (m<10?"0"+m:""+m)+":"+(+s<10?"0"+s:s);
}

function clClipDur(c){
  if(!c)return 0;
  var sp=Math.max(0.1,Math.min(100,+c.speed||1));
  return Math.max(0.3,((+c.trimEnd||3)-(+c.trimStart||0))/sp);
}
function clTotalDur(){
  var tot=0;
  CL.clips.forEach(function(c){tot+=clClipDur(c)});
  return tot;
}
function clSourceById(id){
  for(var i=0;i<CL.sources.length;i++)if(CL.sources[i].id===id)return CL.sources[i];
  return CL.sources[0]||null;
}

function clSetStage(st){
  CL.stage=st;
  if(st!=="editor")clipStopPlayback();
  var s1=document.getElementById("clipSetupView");
  var s2=document.getElementById("clipAnalyzingView");
  var s3=document.getElementById("clipEditorView");
  if(s1)s1.classList.toggle("hidden",st!=="setup");
  if(s2)s2.classList.toggle("hidden",st!=="analyzing");
  if(s3)s3.classList.toggle("hidden",st!=="editor");
  if(st==="editor"){
    clSizeStage();
    clRenderEditorAll();
  }
}

function clPushHist(){
  var snap=JSON.stringify({clips:CL.clips,selIdx:CL.selIdx,resolvedAspect:CL.resolvedAspect});
  if(CL.histIdx<CL.hist.length-1)CL.hist=CL.hist.slice(0,CL.histIdx+1);
  CL.hist.push(snap);
  if(CL.hist.length>40)CL.hist.shift();
  CL.histIdx=CL.hist.length-1;
  CL.dirty=true;
  clSyncUndoBtns();
}
function clSyncUndoBtns(){
  var u=document.getElementById("clUndoBtn"),r=document.getElementById("clRedoBtn");
  if(u)u.disabled=CL.histIdx<=0;
  if(r)r.disabled=CL.histIdx>=CL.hist.length-1;
}
function clUndo(){
  if(CL.histIdx<=0)return;
  CL.histIdx--;
  var st=JSON.parse(CL.hist[CL.histIdx]);
  CL.clips=st.clips||[];CL.selIdx=Math.min(Math.max(0,st.selIdx||0),Math.max(0,CL.clips.length-1));
  CL.resolvedAspect=st.resolvedAspect||CL.resolvedAspect;
  clipStopPlayback();clRenderEditorAll();clSyncUndoBtns();
}
function clRedo(){
  if(CL.histIdx>=CL.hist.length-1)return;
  CL.histIdx++;
  var st=JSON.parse(CL.hist[CL.histIdx]);
  CL.clips=st.clips||[];CL.selIdx=Math.min(Math.max(0,st.selIdx||0),Math.max(0,CL.clips.length-1));
  CL.resolvedAspect=st.resolvedAspect||CL.resolvedAspect;
  clipStopPlayback();clRenderEditorAll();clSyncUndoBtns();
}

function clExtractVideoThumbAndDur(url){
  return new Promise(function(resolve){
    var v=document.createElement("video");
    v.muted=true;v.playsInline=true;v.preload="metadata";v.crossOrigin="anonymous";v.src=url;
    var done=false;
    var finish=function(dur,thumb){
      if(done)return;done=true;
      try{v.pause();v.removeAttribute("src");v.load()}catch(e){}
      resolve({duration:dur>0&&isFinite(dur)?dur:8,thumbUrl:thumb||""});
    };
    var timer=setTimeout(function(){finish(8,"")},5500);
    v.onloadedmetadata=function(){
      var dur=isFinite(v.duration)&&v.duration>0?v.duration:8;
      var seekT=Math.min(Math.max(0.2,dur*0.12),Math.max(0.1,dur-0.1));
      try{v.currentTime=seekT}catch(e){clearTimeout(timer);finish(dur,"")}
    };
    v.onseeked=function(){
      clearTimeout(timer);
      var dur=isFinite(v.duration)&&v.duration>0?v.duration:8;
      var thumb="";
      try{
        var cw=240,ch=Math.max(90,Math.round(cw*(v.videoHeight||180)/(v.videoWidth||320)));
        var cv=document.createElement("canvas");cv.width=cw;cv.height=ch;
        cv.getContext("2d").drawImage(v,0,0,cw,ch);
        thumb=cv.toDataURL("image/jpeg",0.72);
      }catch(e){}
      finish(dur,thumb);
    };
    v.onerror=function(){clearTimeout(timer);finish(8,"")};
  });
}

function clExtractAudioDur(url){
  return new Promise(function(resolve){
    var a=document.createElement("audio");a.preload="metadata";a.src=url;
    var done=false;
    var fin=function(d){if(done)return;done=true;try{a.removeAttribute("src");a.load()}catch(e){}resolve(d>0&&isFinite(d)?d:30)};
    var tm=setTimeout(function(){fin(30)},3500);
    a.onloadedmetadata=function(){clearTimeout(tm);fin(a.duration)};
    a.onerror=function(){clearTimeout(tm);fin(30)};
  });
}

function clSampleSourceFrames(src,count){
  count=count||6;
  if(src.kind==="image"){
    var arr=[];
    for(var i=0;i<count;i++)arr.push(src.thumbUrl||src.url);
    return Promise.resolve(arr);
  }
  if(src.frames&&src.frames.length>=count)return Promise.resolve(src.frames.slice(0,count));
  return new Promise(function(resolve){
    var v=document.createElement("video");
    v.muted=true;v.playsInline=true;v.preload="auto";v.crossOrigin="anonymous";v.src=src.url;
    var frames=[];
    var idx=0;
    var dur=Math.max(1,+src.duration||8);
    var finished=false;
    var done=function(){
      if(finished)return;finished=true;
      try{v.pause();v.removeAttribute("src");v.load()}catch(e){}
      if(!frames.length&&src.thumbUrl)frames.push(src.thumbUrl);
      if(frames.length)src.frames=frames.slice();
      resolve(frames);
    };
    var guard=setTimeout(done,9000);
    var grabNext=function(){
      if(idx>=count){clearTimeout(guard);done();return}
      var frac=(idx+0.5)/count;
      var t=Math.min(Math.max(0.05,dur*frac),Math.max(0.05,dur-0.08));
      try{v.currentTime=t}catch(e){idx++;grabNext()}
    };
    v.onloadedmetadata=function(){
      if(isFinite(v.duration)&&v.duration>0)dur=v.duration;
      grabNext();
    };
    v.onseeked=function(){
      try{
        var cw=200,ch=Math.max(76,Math.round(cw*(v.videoHeight||180)/(v.videoWidth||320)));
        var cv=document.createElement("canvas");cv.width=cw;cv.height=ch;
        cv.getContext("2d").drawImage(v,0,0,cw,ch);
        frames.push(cv.toDataURL("image/jpeg",0.68));
      }catch(e){}
      idx++;
      grabNext();
    };
    v.onerror=function(){clearTimeout(guard);done()};
  });
}

function clRenderSourcesUI(){
  var strip=document.getElementById("clSourceStrip");
  var badge=document.getElementById("clMediaCountBadge");
  var mRow=document.getElementById("clMusicRow");
  if(badge)badge.textContent=CL.sources.length+" media";
  if(strip){
    strip.innerHTML="";
    if(!CL.sources.length){
      var empty=document.createElement("div");
      empty.style.cssText="font-size:12px;color:#64748b;padding:8px 2px";
      empty.textContent="Import videos, photos, audio, or a YouTube/web link to get started.";
      strip.appendChild(empty);
    }else{
      CL.sources.forEach(function(s,ix){
        var card=document.createElement("div");card.className="clSourceCard";
        var th=document.createElement("div");th.className="clSourceThumb";
        if(s.thumbUrl){var im=document.createElement("img");im.src=s.thumbUrl;th.appendChild(im)}
        else{th.innerHTML=icon(s.kind==="video"?"film":"image",20)}
        card.appendChild(th);
        var du=document.createElement("span");du.className="clSourceDur";du.textContent=s.kind==="image"?"IMG":clFmtMMSS(s.duration);
        card.appendChild(du);
        var rm=document.createElement("button");rm.type="button";rm.className="clSourceRm";rm.innerHTML="&times;";
        rm.onclick=function(){
          CL.sources.splice(ix,1);
          clRenderSourcesUI();
        };
        card.appendChild(rm);
        var mt=document.createElement("div");mt.className="clSourceMeta";mt.textContent=s.name;
        card.appendChild(mt);
        strip.appendChild(card);
      });
    }
  }
  if(mRow){
    if(CL.music){
      mRow.classList.remove("hidden");
      mRow.innerHTML='<span class="clMusicTag">'+icon("music",13)+'<span>'+esc(CL.music.name)+' · '+clFmtMMSS(CL.music.duration)+'</span><button type="button" id="clRmMusicBtn" style="color:#f87171;font-weight:900;margin-left:4px">&times;</button></span>';
      var rb=document.getElementById("clRmMusicBtn");
      if(rb)rb.onclick=function(){CL.music=null;clRenderSourcesUI()};
    }else{
      mRow.classList.add("hidden");
      mRow.innerHTML="";
    }
  }
}

async function clAddMediaFiles(fileList){
  var files=Array.prototype.slice.call(fileList||[]);
  if(!files.length)return;
  for(var i=0;i<files.length;i++){
    var f=files[i];
    if(f.size>MAX_MEDIA_BYTES){toast(f.name+" exceeds 1GB limit");continue}
    var isImg=/^image\//i.test(f.type);
    var isVid=/^video\//i.test(f.type);
    if(!isImg&&!isVid)continue;
    var url=URL.createObjectURL(f);
    if(isImg){
      CL.sources.push({id:uid(),name:f.name,kind:"image",duration:4,url:url,blob:f,thumbUrl:url,frames:[]});
    }else{
      var info=await clExtractVideoThumbAndDur(url);
      CL.sources.push({id:uid(),name:f.name,kind:"video",duration:info.duration,url:url,blob:f,thumbUrl:info.thumbUrl,frames:[]});
    }
  }
  clRenderSourcesUI();
  toast("Added "+files.length+" file"+(files.length>1?"s":""));
}

async function clAddAudioFile(file){
  if(!file)return;
  var url=URL.createObjectURL(file);
  var dur=await clExtractAudioDur(url);
  CL.music={id:uid(),name:file.name,duration:dur,url:url,blob:file};
  clRenderSourcesUI();
  if(CL.stage==="editor"){
    var au=document.getElementById("clStageAudio");
    if(au)au.src=CL.music.url;
    clRenderClipStrip();
  }
  toast("Music track attached: "+file.name);
}

function clOpenLinkImportModal(){
  var wrap=document.createElement("div");
  var inp=textInput("","https://youtube.com/watch?v=... or webpage URL");
  wrap.appendChild(field("YouTube or Webpage URL",inp));
  var note=document.createElement("div");
  note.style.cssText="font-size:12px;color:var(--mut);margin-top:6px;line-height:1.5";
  note.textContent="Paste any YouTube video URL (no sign-in or keys needed) or any webpage link to import media directly into AI Clipper.";
  wrap.appendChild(note);
  openModal({
    title:"Import YouTube / Web Media to AI Clipper",
    body:wrap,
    actions:[
      {label:"Cancel"},
      {label:"Import",kind:"btn-primary",icon:"download",keep:true,onClick:async function(){
        var raw=(inp.value||"").trim();
        if(!raw){toast("Enter a URL first");return}
        closeModal();
        toast("Importing media from link...");
        try{
          var isYt=/(youtube\.com|youtu\.be)/i.test(raw);
          if(isYt){
            var data=null;
            try{data=await AI.postJson("/api/tools/youtube/download",{url:raw})}
            catch(e1){
              try{data=await AI.postJson("/api/tools/youtube/inspect",{url:raw})}
              catch(e2){data=await CANVAS_RT.inspectYouTubeOembed(raw)}
            }
            var vid=(data&&data.videoId)||ytId(raw)||"";
            if(!vid)throw new Error("Could not recognize a valid YouTube video URL.");
            var ytTitle=(data&&data.title)||("YouTube Video ("+vid+")");
            var ytThumb=(data&&data.thumbnail)||("https://i.ytimg.com/vi/"+vid+"/hqdefault.jpg");
            var dur=(data&&(data.clippedDurationSec||data.fullDurationSec||data.durationSec||data.duration))||60;
            if(data&&data.mode==="file"&&data.url){
              CL.sources.push({id:uid(),name:ytTitle,kind:"video",duration:dur,url:data.url,youtubeId:vid,youtubeUrl:raw,blob:null,thumbUrl:ytThumb,frames:[]});
            }else{
              CL.sources.push({id:uid(),name:ytTitle,kind:"youtube",duration:dur,url:ytThumb,youtubeId:vid,youtubeUrl:raw,blob:null,thumbUrl:ytThumb,frames:[]});
            }
            clRenderSourcesUI();
            toast("Imported YouTube video: "+ytTitle);
          }else{
            var sdata=await AI.postJson("/api/tools/scrape-url",{url:raw});
            var mediaList=(sdata.media||[]).filter(function(m){return m.kind==="video"||m.kind==="image"}).slice(0,3);
            if(!mediaList.length){toast("No downloadable video/image found on that page");return}
            var added=0;
            for(var mi=0;mi<mediaList.length;mi++){
              var m=mediaList[mi];
              var dd=await AI.postJson("/api/tools/download-media",{url:m.url,kind:m.kind});
              if(dd&&dd.url){
                CL.sources.push({id:uid(),name:dd.name||("Web "+m.kind),kind:m.kind==="video"?"video":"image",duration:m.kind==="video"?12:4,url:dd.url,blob:null,thumbUrl:m.kind==="image"?dd.url:"",frames:[]});
                added++;
              }
            }
            clRenderSourcesUI();
            toast(added?("Imported "+added+" media asset"+(added>1?"s":"")):"Could not download web media");
          }
        }catch(err){
          toast("Link import error: "+(err&&err.message?err.message:String(err)));
        }
      }}
    ]
  });
}

function clOpenPickerSheet(title,options,currentVal,onSelect){
  var back=document.getElementById("clSheetBack");
  var tEl=document.getElementById("clSheetTitle");
  var grid=document.getElementById("clSheetGrid");
  if(!back||!tEl||!grid)return;
  tEl.textContent=title;
  grid.innerHTML="";
  options.forEach(function(opt){
    var b=document.createElement("button");
    b.type="button";
    b.className="clSheetOpt"+(opt===currentVal?" sel":"");
    b.textContent=opt;
    b.onclick=function(){
      onSelect(opt);
      back.classList.add("hidden");
    };
    grid.appendChild(b);
  });
  back.classList.remove("hidden");
}

function clSyncSetupPrefsUI(){
  var d=document.getElementById("clDurValEl");if(d)d.textContent=CL.durationPref;
  var e=document.getElementById("clEditStyleValEl");if(e)e.textContent=CL.editStyle;
  var a=document.getElementById("clAspectValEl");if(a)a.textContent=CL.aspect;
  var sw=document.getElementById("clAutoArrangeSw");
  if(sw){sw.classList.toggle("on",!!CL.autoArrange);sw.setAttribute("aria-pressed",CL.autoArrange?"true":"false")}
}

async function runClipperAnalysis(){
  if(!CL.sources.length){
    toast("Please add at least one video or image first");
    var fi=document.getElementById("clMediaFileInp");if(fi)fi.click();
    return;
  }
  CL.analyzeAbort=false;
  clSetStage("analyzing");
  var pctEl=document.getElementById("clAnalyzePctEl");
  var subEl=document.getElementById("clAnalyzeSubEl");
  var barEl=document.getElementById("clAnalyzeBarEl");
  var pct=6;
  var setPct=function(v,msg){
    pct=Math.max(pct,Math.min(99.5,v));
    if(pctEl)pctEl.textContent="Creating clips... "+pct.toFixed(2)+"%";
    if(barEl)barEl.style.width=pct.toFixed(1)+"%";
    if(msg&&subEl)subEl.textContent=msg;
  };
  setPct(8,"Extracting keyframes from your footage...");
  if(CL.analyzeTimer)clearInterval(CL.analyzeTimer);
  CL.analyzeTimer=setInterval(function(){
    if(pct<92)setPct(pct+(92-pct)*0.07);
  },260);

  try{
    var payloadSources=[];
    for(var i=0;i<CL.sources.length;i++){
      if(CL.analyzeAbort)return;
      var s=CL.sources[i];
      var sampleUrl=s.thumbUrl||"";
      if(s.kind==="video"){
        var frs=await clSampleSourceFrames(s,4);
        if(frs.length)sampleUrl=frs[Math.floor(frs.length/2)]||frs[0];
      }
      setPct(12+((i+1)/CL.sources.length)*28,"Inspecting "+s.name+" ("+(i+1)+"/"+CL.sources.length+")...");
      payloadSources.push({
        index:i,
        name:s.name,
        kind:s.kind,
        duration:Math.max(1,+s.duration||5),
        youtubeUrl:s.youtubeUrl||undefined,
        frameDataUrl:sampleUrl&&sampleUrl.indexOf("data:image/")===0?sampleUrl:undefined
      });
    }
    if(CL.analyzeAbort)return;
    setPct(46,"Hang tight while we analyze your footage to find the highlights...");

    var promptVal=(document.getElementById("clPromptInp")?document.getElementById("clPromptInp").value:"").trim();
    var enabledFeats=Object.keys(CL.features).filter(function(k){return CL.features[k]});
    var res=await AI.runClipper({
      model:DB.global.model||"default",
      stylePreset:CL.stylePreset,
      durationPref:CL.durationPref,
      editStyle:CL.editStyle,
      aspect:CL.aspect,
      autoArrange:CL.autoArrange,
      prompt:promptVal,
      features:enabledFeats,
      musicName:CL.music?CL.music.name:undefined,
      musicDuration:CL.music?CL.music.duration:undefined,
      sources:payloadSources
    });
    if(CL.analyzeAbort)return;
    clearInterval(CL.analyzeTimer);CL.analyzeTimer=0;
    setPct(99.9,"Building your edited clip sequence...");

    var rawClips=Array.isArray(res&&res.clips)?res.clips:[];
    if(!rawClips.length)throw new Error("AI returned no clips.");
    CL.clips=rawClips.map(function(rc,idx){
      var sIdx=Math.max(0,Math.min(CL.sources.length-1,Math.floor(+rc.sourceIndex||0)));
      var src=CL.sources[sIdx];
      var maxD=Math.max(1,+src.duration||5);
      var tS=Math.max(0,Math.min(maxD-0.4,+rc.trimStart||0));
      var tE=Math.max(tS+0.4,Math.min(maxD,+rc.trimEnd||Math.min(maxD,tS+3)));
      return{
        id:uid(),
        sourceId:src.id,
        title:String(rc.title||("Clip "+(idx+1))).slice(0,40),
        trimStart:Math.round(tS*100)/100,
        trimEnd:Math.round(tE*100)/100,
        mask:CL.features.masks?(rc.mask||"none"):"none",
        transition:CL.features.transitions?(rc.transition||"cut"):"cut",
        fx:CL.features.effects?(rc.fx||"none"):"none",
        speed:CL.features.speeds?Math.max(0.5,Math.min(3,+rc.speed||1)):1,
        scale:rc.crop==="zoom140"?150:(rc.crop==="zoom120"?130:Math.max(100,Math.min(175,+rc.scale||100))),
        reason:String(rc.note||rc.reason||"")
      };
    });
    CL.directorNote=res.directorNote||"";
    CL.resolvedAspect=(CL.aspect!=="Auto"&&ED_ASPECTS[CL.aspect])?CL.aspect:(ED_ASPECTS[res.recommendedAspect]?res.recommendedAspect:"16:9");
    CL.selIdx=0;
    CL.playTime=0;
    CL.activeClipIdx=-1;
    CL.drawerOpen=true;
    CL.hist=[];CL.histIdx=-1;
    clPushHist();
    CL.dirty=true;

    var au=document.getElementById("clStageAudio");
    if(au)au.src=CL.music?CL.music.url:"";
    clSetStage("editor");
    toast("AI Clipper created "+CL.clips.length+" clips!");
  }catch(err){
    clearInterval(CL.analyzeTimer);CL.analyzeTimer=0;
    if(CL.analyzeAbort)return;
    clSetStage("setup");
    toast("AI Clipper error: "+(err&&err.message?err.message:String(err)));
  }
}

function clSizeStage(){
  var area=document.getElementById("clStageArea");
  var frame=document.getElementById("clStageFrame");
  if(!area||!frame)return;
  var asp=ED_ASPECTS[CL.resolvedAspect]||ED_ASPECTS["16:9"];
  var r=area.getBoundingClientRect();
  var maxW=Math.max(180,r.width-24);
  var maxH=Math.max(160,r.height-42);
  var h=maxW*asp.h/asp.w,w=maxW;
  if(h>maxH){h=maxH;w=maxH*asp.w/asp.h}
  frame.style.width=Math.floor(w)+"px";
  frame.style.height=Math.floor(h)+"px";
}

function clClipTimeRange(idx){
  var acc=0;
  for(var i=0;i<idx&&i<CL.clips.length;i++)acc+=clClipDur(CL.clips[i]);
  var dur=idx<CL.clips.length?clClipDur(CL.clips[idx]):0;
  return{start:acc,end:acc+dur,dur:dur};
}

function clFindClipAtTime(t){
  var acc=0;
  for(var i=0;i<CL.clips.length;i++){
    var d=clClipDur(CL.clips[i]);
    if(t<acc+d||i===CL.clips.length-1){
      return{index:i,clip:CL.clips[i],localT:Math.max(0,Math.min(d,t-acc)),clipDur:d};
    }
    acc+=d;
  }
  return null;
}

function clPaintPlayIcons(){
  var b1=document.getElementById("clPlayBtn");
  var b2=document.getElementById("clTrimPlayBtn");
  var ic=icon(CL.playing?"pause":"play",15);
  if(b1)b1.innerHTML=ic;
  if(b2)b2.innerHTML=ic;
}

function clRenderStageAt(t,forceSeek){
  var tot=clTotalDur();
  t=Math.max(0,Math.min(tot,t));
  CL.playTime=t;
  var tc=document.getElementById("clTimecodeEl");
  if(tc)tc.innerHTML=clFmtMMSS(t)+' <span>| '+clFmtMMSS(tot)+'</span>';
  var pf=document.getElementById("clProgFill");
  if(pf)pf.style.width=(tot>0?Math.min(100,(t/tot)*100):0).toFixed(2)+"%";

  var hit=clFindClipAtTime(t);
  var v=document.getElementById("clStageVideo");
  var im=document.getElementById("clStageImg");
  var ytEl=document.getElementById("clStageYt");
  var vig=document.getElementById("clStageVignette");
  var fl=document.getElementById("clStageFlash");
  var badges=document.getElementById("clStageBadges");
  if(!hit||!v||!im)return;

  var c=hit.clip,src=clSourceById(c.sourceId);
  if(!src)return;
  var clipChanged=(CL.activeClipIdx!==hit.index);
  CL.activeClipIdx=hit.index;
  if(clipChanged&&CL.selIdx!==hit.index){
    CL.selIdx=hit.index;
    clRenderClipStrip();
    clRenderActiveClipControls();
  }

  var speed=Math.max(0.1,Math.min(100,+c.speed||1));
  var srcT=Math.min(Math.max(0,+src.duration||5),(+c.trimStart||0)+hit.localT*speed);
  var activeMediaEl=null;

  if(src.kind==="youtube"&&src.youtubeId&&ytEl){
    if(!v.paused){try{v.pause()}catch(e){}}
    v.classList.add("hidden");
    im.classList.add("hidden");
    ytEl.classList.remove("hidden");
    var stSec=Math.max(0,Math.floor(+c.trimStart||0));
    var enSec=Math.max(stSec+1,Math.ceil(+c.trimEnd||(stSec+4)));
    var ytKey=src.youtubeId+"_"+stSec+"_"+enSec;
    var wantPlay=CL.playing?"1":"0";
    var baseEmbed="https://www.youtube.com/embed/"+encodeURIComponent(src.youtubeId)+"?start="+stSec+"&end="+enSec+"&modestbranding=1&rel=0&playsinline=1";
    ytEl.dataset.ytPausedUrl=baseEmbed+"&autoplay=0";
    if(ytEl.dataset.ytKey!==ytKey||ytEl.dataset.ytPlaying!==wantPlay||forceSeek){
      ytEl.dataset.ytKey=ytKey;
      ytEl.dataset.ytPlaying=wantPlay;
      ytEl.src=baseEmbed+"&autoplay="+wantPlay;
    }
    activeMediaEl=ytEl;
  }else if(src.kind==="video"){
    if(ytEl){ytEl.classList.add("hidden");if(ytEl.src){ytEl.src="";ytEl.dataset.ytKey=""}}
    im.classList.add("hidden");
    v.classList.remove("hidden");
    if(v.dataset.srcId!==src.id){
      v.dataset.srcId=src.id;
      v.src=src.url;
    }
    try{v.playbackRate=speed}catch(e){}
    if(CL.playing){
      if(clipChanged||forceSeek||(v.readyState>=1&&Math.abs((v.currentTime||0)-srcT)>0.55)){
        try{v.currentTime=srcT}catch(e){}
      }
      if(v.paused){v.play().catch(function(){v.muted=true;v.play().catch(function(){})})}
    }else{
      if(!v.paused){try{v.pause()}catch(e){}}
      if(v.readyState>=1&&Math.abs((v.currentTime||0)-srcT)>0.05){
        try{v.currentTime=srcT}catch(e){}
      }
    }
    activeMediaEl=v;
  }else{
    if(!v.paused){try{v.pause()}catch(e){}}
    if(ytEl){ytEl.classList.add("hidden");if(ytEl.src){ytEl.src="";ytEl.dataset.ytKey=""}}
    v.classList.add("hidden");
    im.classList.remove("hidden");
    if(im.src!==src.url)im.src=src.url;
    activeMediaEl=im;
  }

  // Real-time Mask, Transition, Effect & Crop/Zoom
  var maskInfo=clipMaskStyle(c.mask);
  var trDur=0.45,trP=Math.min(1,hit.localT/trDur);
  var sc=(+c.scale||100)/100;
  var tf="scale("+sc.toFixed(3)+")";
  var op=1,extraFl="",flashOp=0;
  if(c.transition&&c.transition!=="cut"&&trP<1){
    if(c.transition==="fade"){op=trP}
    else if(c.transition==="flash"){flashOp=(1-trP)*0.85}
    else if(c.transition==="zoomIn"){tf="scale("+(sc*(1.3-0.3*trP)).toFixed(3)+")"}
    else if(c.transition==="slideLeft"){tf="translateX("+((1-trP)*24).toFixed(1)+"%) scale("+sc.toFixed(3)+")"}
    else if(c.transition==="blur"){extraFl=" blur("+((1-trP)*10).toFixed(1)+"px)"}
    else if(c.transition==="glitch"){tf="translateX("+(Math.sin(trP*42)*(1-trP)*12).toFixed(1)+"px) scale("+sc.toFixed(3)+")";extraFl=" hue-rotate("+Math.round((1-trP)*110)+"deg) contrast(1.45)"}
  }
  var baseFx=(c.fx&&c.fx!=="none"&&ED_FX[c.fx])?ED_FX[c.fx]:"";
  activeMediaEl.style.clipPath=maskInfo.clipPath||"";
  activeMediaEl.style.webkitClipPath=maskInfo.clipPath||"";
  activeMediaEl.style.transform=tf;
  activeMediaEl.style.opacity=op.toFixed(3);
  activeMediaEl.style.filter=(baseFx+extraFl+(maskInfo.extraFilter||"")).trim();
  if(vig)vig.style.opacity=maskInfo.vignette?"1":"0";
  if(fl)fl.style.opacity=flashOp.toFixed(3);

  if(badges){
    var pills=['<span class="clStagePill cyan">Clip '+(hit.index+1)+' / '+CL.clips.length+'</span>'];
    if(c.mask&&c.mask!=="none")pills.push('<span class="clStagePill">Mask: '+esc(c.mask)+'</span>');
    if(c.transition&&c.transition!=="cut")pills.push('<span class="clStagePill">Trans: '+esc(c.transition)+'</span>');
    if(c.fx&&c.fx!=="none")pills.push('<span class="clStagePill">FX: '+esc(c.fx)+'</span>');
    if(speed!==1)pills.push('<span class="clStagePill">'+speed+'×</span>');
    badges.innerHTML=pills.join("");
  }

  // Update filmstrip playhead if showing active clip
  if(hit.index===CL.selIdx){
    var head=document.getElementById("clTrimHead");
    var maxD=Math.max(0.5,+src.duration||5);
    if(head)head.style.left=Math.max(0,Math.min(100,(srcT/maxD)*100)).toFixed(2)+"%";
  }

  // Sync background music track
  var au=document.getElementById("clStageAudio");
  if(au&&CL.music){
    var auT=t%Math.max(1,CL.music.duration||30);
    if(CL.playing){
      if(Math.abs((au.currentTime||0)-auT)>0.6){try{au.currentTime=auT}catch(e){}}
      if(au.paused){au.play().catch(function(){})}
    }else if(!au.paused){
      try{au.pause()}catch(e){}
    }
  }
}

function clLoop(ts){
  if(!CL.playing)return;
  if(!CL.lastTs)CL.lastTs=ts;
  var dt=Math.min(0.1,(ts-CL.lastTs)/1000);
  CL.lastTs=ts;
  var tot=clTotalDur();
  var nextT=CL.playTime+dt;
  if(nextT>=tot){
    CL.playTime=0;
    clipStopPlayback();
    clRenderStageAt(0,true);
    return;
  }
  clRenderStageAt(nextT,false);
  CL.raf=requestAnimationFrame(clLoop);
}

function clTogglePlay(){
  if(!CL.clips.length)return;
  if(CL.playing){
    clipStopPlayback();
    return;
  }
  if(CL.playTime>=clTotalDur()-0.05)CL.playTime=0;
  CL.playing=true;
  CL.lastTs=0;
  clPaintPlayIcons();
  clRenderStageAt(CL.playTime,true);
  CL.raf=requestAnimationFrame(clLoop);
}

function clSelectClip(idx,seekToClip){
  if(!CL.clips.length)return;
  CL.selIdx=Math.max(0,Math.min(CL.clips.length-1,idx));
  if(seekToClip){
    var rg=clClipTimeRange(CL.selIdx);
    CL.playTime=rg.start;
    clRenderStageAt(CL.playTime,true);
  }
  clRenderClipStrip();
  clRenderActiveClipControls();
}

function clRenderClipStrip(){
  var row=document.getElementById("clClipStripRow");
  if(!row)return;
  row.innerHTML="";

  // Music button on left (Screenshots 7 & 8)
  var mb=document.createElement("button");
  mb.type="button";
  mb.className="clMusicBtn"+(CL.music?" has":"");
  mb.innerHTML=icon("music",14)+'<span>'+(CL.music?clFmtMMSS(CL.music.duration):"Music")+'</span>';
  mb.title=CL.music?("Music: "+CL.music.name+" (click to change)"):("Add background music");
  mb.onclick=function(){
    var inp=document.getElementById("clAudioFileInp");
    if(inp)inp.click();
  };
  row.appendChild(mb);

  CL.clips.forEach(function(c,ix){
    var src=clSourceById(c.sourceId);
    var th=document.createElement("button");
    th.type="button";
    th.className="clClipThumb"+(ix===CL.selIdx?" active":"");
    if(src&&src.thumbUrl){
      var im=document.createElement("img");im.src=src.thumbUrl;th.appendChild(im);
    }
    var nm=document.createElement("span");nm.className="clClipNum";nm.textContent=String(ix+1);
    th.appendChild(nm);
    var du=document.createElement("span");du.className="clClipDurTag";du.textContent=clClipDur(c).toFixed(1)+"s";
    th.appendChild(du);
    th.onclick=function(){clSelectClip(ix,true)};
    row.appendChild(th);
  });
}

function clRenderTrimUI(){
  var c=CL.clips[CL.selIdx];
  if(!c)return;
  var src=clSourceById(c.sourceId);
  var maxD=Math.max(0.5,+src.duration||5);
  var pL=Math.max(0,Math.min(96,(c.trimStart/maxD)*100));
  var pR=Math.max(pL+4,Math.min(100,(c.trimEnd/maxD)*100));
  var dL=document.getElementById("clTrimDimL");
  var dR=document.getElementById("clTrimDimR");
  var win=document.getElementById("clTrimWin");
  if(dL)dL.style.width=pL.toFixed(2)+"%";
  if(dR)dR.style.width=(100-pR).toFixed(2)+"%";
  if(win){win.style.left=pL.toFixed(2)+"%";win.style.width=(pR-pL).toFixed(2)+"%"}
  var inL=document.getElementById("clTrimInLbl");if(inL)inL.textContent="In: "+clFmtTenth(c.trimStart);
  var outL=document.getElementById("clTrimOutLbl");if(outL)outL.textContent="Out: "+clFmtTenth(c.trimEnd)+" ("+clClipDur(c).toFixed(1)+"s)";
  var ttL=document.getElementById("clTrimClipTitle");if(ttL)ttL.textContent="Clip "+(CL.selIdx+1)+" · "+(c.title||"Highlight");
}

function clRenderActiveClipControls(){
  var c=CL.clips[CL.selIdx];
  if(!c)return;
  var src=clSourceById(c.sourceId);
  var mSel=document.getElementById("clMaskSel");if(mSel)mSel.value=c.mask||"none";
  var tSel=document.getElementById("clTransSel");if(tSel)tSel.value=c.transition||"cut";
  var fSel=document.getElementById("clFxSel");if(fSel)fSel.value=c.fx||"none";
  var sSel=document.getElementById("clSpeedSel");if(sSel)sSel.value=String(c.speed||1);
  var cSel=document.getElementById("clCropSel");if(cSel)cSel.value=String(c.scale||100);
  var mvL=document.getElementById("clMoveLeftBtn");if(mvL)mvL.disabled=CL.selIdx<=0;
  var mvR=document.getElementById("clMoveRightBtn");if(mvR)mvR.disabled=CL.selIdx>=CL.clips.length-1;
  var delB=document.getElementById("clDelClipBtn");if(delB)delB.disabled=CL.clips.length<=1;
  clRenderTrimUI();

  // Hydrate visual filmstrip frames for active clip's source
  var frBox=document.getElementById("clFilmFrames");
  if(frBox&&src){
    if(frBox.dataset.sourceId!==src.id){
      frBox.dataset.sourceId=src.id;
      frBox.innerHTML="";
      clSampleSourceFrames(src,8).then(function(frames){
        if(frBox.dataset.sourceId!==src.id)return;
        frBox.innerHTML="";
        (frames.length?frames:[src.thumbUrl||""]).forEach(function(u){
          if(!u)return;
          var im=document.createElement("img");im.src=u;frBox.appendChild(im);
        });
      });
    }
  }
}

function clRenderEditorAll(){
  var dn=document.getElementById("clDirNoteEl");
  if(dn)dn.textContent=CL.directorNote||"";
  var ep=document.getElementById("clExpandedPanel");
  if(ep)ep.classList.toggle("hidden",!CL.drawerOpen);
  var etTxt=document.getElementById("clEditToggleTxt");
  if(etTxt)etTxt.textContent=CL.drawerOpen?"Hide":"Edit";
  var etIc=document.getElementById("clEditToggleIc");
  if(etIc)etIc.style.transform=CL.drawerOpen?"rotate(0deg)":"rotate(180deg)";
  clRenderClipStrip();
  clRenderActiveClipControls();
  clRenderStageAt(CL.playTime,true);
  clSyncUndoBtns();
  clPaintPlayIcons();
}

async function clSaveToTimeline(){
  if(!CL.clips.length)return;
  clipStopPlayback();
  var btn=document.getElementById("clSaveTimelineBtn");
  if(btn)btn.disabled=true;
  toast("Saving clips to Workspace Timeline...");
  try{
    var promptVal=(document.getElementById("clPromptInp")?document.getElementById("clPromptInp").value:"").trim();
    var pName=promptVal?("AI Clip: "+promptVal.slice(0,32)):("AI Clipper · "+CL.stylePreset);
    var proj=mkProject(pName,DB.filter||"General");
    proj.editor={clips:[],sel:null,aspect:CL.resolvedAspect||"16:9",videoTracks:["V1"]};

    // Persist each unique used source into MediaDB and project.media
    var sourceMediaMap={};
    var usedSrcIds={};
    CL.clips.forEach(function(c){usedSrcIds[c.sourceId]=true});
    for(var i=0;i<CL.sources.length;i++){
      var s=CL.sources[i];
      if(!usedSrcIds[s.id])continue;
      var mid=uid();
      var isYtSrc=(s.kind==="youtube"&&s.youtubeId);
      var blob=isYtSrc?null:s.blob;
      if(!isYtSrc&&!blob&&s.url){
        try{var rr=await fetch(s.url);if(rr.ok)blob=await rr.blob()}catch(e){}
      }
      if(blob){
        await MediaDB.put(mid,blob);
        try{MEDIA_URLS[mid]=URL.createObjectURL(blob)}catch(e){}
      }
      proj.media.push({
        id:mid,kind:isYtSrc?"video":s.kind,name:s.name,size:blob?blob.size:0,
        mime:isYtSrc?"video/youtube":(blob?blob.type:(s.kind==="video"?"video/mp4":"image/jpeg")),
        url:isYtSrc?(s.youtubeUrl||s.url):(blob?"":s.url),dur:s.duration,thumbUrl:s.thumbUrl||"",
        youtubeId:s.youtubeId||""
      });
      sourceMediaMap[s.id]=mid;
    }

    // Build sequential timeline clips preserving masks, transitions, effects, speed, scale, trims!
    var cursor=0;
    CL.clips.forEach(function(c){
      var src=clSourceById(c.sourceId);
      var mid=sourceMediaMap[c.sourceId];
      if(!src||!mid)return;
      var dur=Math.round(clClipDur(c)*100)/100;
      var tc=normLayer({
        id:uid(),
        kind:src.kind==="youtube"?"video":src.kind,
        mediaId:mid,
        src:"",
        name:c.title||src.name,
        track:"V1",
        start:Math.round(cursor*100)/100,
        dur:dur,
        mediaOffset:Math.round((+c.trimStart||0)*100)/100,
        speed:+c.speed||1,
        scale:+c.scale||100,
        fx:c.fx||"none",
        mask:c.mask||"none",
        transition:c.transition||"cut",
        x:50,y:50
      });
      proj.editor.clips.push(tc);
      cursor+=dur;
    });

    // Add background music track on A1 if attached
    if(CL.music){
      var amid=uid();
      var ablob=CL.music.blob;
      if(ablob){
        await MediaDB.put(amid,ablob);
        try{MEDIA_URLS[amid]=URL.createObjectURL(ablob)}catch(e){}
      }
      proj.media.push({id:amid,kind:"audio",name:CL.music.name,size:ablob?ablob.size:0,mime:ablob?ablob.type:"audio/mpeg",dur:CL.music.duration});
      proj.editor.clips.push(normLayer({
        id:uid(),kind:"audio",mediaId:amid,src:"",name:CL.music.name,
        start:0,dur:Math.max(1,Math.round(cursor*100)/100),x:50,y:90,scale:100,volume:85
      }));
    }

    if(proj.editor.clips.length)proj.editor.sel=proj.editor.clips[0].id;
    if(CL.directorNote){
      proj.messages.push({id:uid(),role:"ai",done:true,t:now(),text:"**AI Clipper Sequence Imported**\n\n"+CL.directorNote+"\n\n- **Clips:** "+CL.clips.length+"\n- **Total Duration:** "+clFmtMMSS(cursor)+"\n- **Aspect Ratio:** "+(CL.resolvedAspect||"16:9")});
    }
    DB.projects.unshift(proj);
    CL.dirty=false;
    save();
    openProject(proj.id);
    toast("Saved "+CL.clips.length+" clips to Workspace Timeline!");
  }catch(err){
    toast("Save failed: "+(err&&err.message?err.message:String(err)));
  }finally{
    if(btn)btn.disabled=false;
  }
}

async function clExportWebM(){
  if(!CL.clips.length||CL.exporting)return;
  if(typeof MediaRecorder==="undefined"){toast("MediaRecorder not supported in this browser");return}
  clipStopPlayback();
  CL.exporting=true;
  var btn=document.getElementById("clExportBtn");
  if(btn){btn.disabled=true;btn.textContent="Exporting..."}
  toast("Rendering AI Clipper WebM export...");

  try{
    var asp=ED_ASPECTS[CL.resolvedAspect]||ED_ASPECTS["16:9"];
    var W=asp.w>=asp.h?960:540,H=Math.round(W*asp.h/asp.w);
    var cv=document.createElement("canvas");cv.width=W;cv.height=H;
    var ctx=cv.getContext("2d");
    var stream=cv.captureStream(30);
    var mime=MediaRecorder.isTypeSupported("video/webm;codecs=vp9")?"video/webm;codecs=vp9":"video/webm";
    var rec=new MediaRecorder(stream,{mimeType:mime});
    var chunks=[];
    rec.ondataavailable=function(e){if(e.data&&e.data.size)chunks.push(e.data)};

    var doneP=new Promise(function(res){rec.onstop=function(){res(new Blob(chunks,{type:"video/webm"}))}});
    rec.start(250);

    var tot=clTotalDur();
    var startWall=performance.now();
    var v=document.getElementById("clStageVideo");
    var im=document.getElementById("clStageImg");

    CL.playing=true;
    await new Promise(function(resolve){
      var step=function(){
        var elapsed=(performance.now()-startWall)/1000;
        if(elapsed>=tot){
          CL.playing=false;
          resolve();
          return;
        }
        clRenderStageAt(elapsed,false);
        ctx.save();
        ctx.fillStyle="#000";ctx.fillRect(0,0,W,H);
        var hit=clFindClipAtTime(elapsed);
        if(hit){
          var c=hit.clip,src=clSourceById(c.sourceId);
          var drawEl=(src&&src.kind==="video")?v:im;
          // Apply canvas mask clipping
          if(c.mask==="circle"){ctx.beginPath();ctx.arc(W/2,H/2,Math.min(W,H)*0.42,0,Math.PI*2);ctx.clip()}
          else if(c.mask==="split"){ctx.beginPath();ctx.rect(W*0.22,0,W*0.56,H);ctx.clip()}
          else if(c.mask==="filmstrip"){ctx.beginPath();ctx.rect(0,H*0.13,W,H*0.74);ctx.clip()}
          else if(c.mask==="diagonal"){ctx.beginPath();ctx.moveTo(W*0.08,0);ctx.lineTo(W,0);ctx.lineTo(W*0.92,H);ctx.lineTo(0,H);ctx.closePath();ctx.clip()}
          else if(c.mask==="diamond"){ctx.beginPath();ctx.moveTo(W/2,H*0.04);ctx.lineTo(W*0.96,H/2);ctx.lineTo(W/2,H*0.96);ctx.lineTo(W*0.04,H/2);ctx.closePath();ctx.clip()}

          var trP=Math.min(1,hit.localT/0.45);
          var sc=(+c.scale||100)/100;
          var dx=0;
          if(c.transition==="fade"&&trP<1)ctx.globalAlpha=trP;
          if(c.transition==="zoomIn"&&trP<1)sc*=(1.3-0.3*trP);
          if(c.transition==="slideLeft"&&trP<1)dx=(1-trP)*W*0.24;
          var fl=(c.fx&&c.fx!=="none"&&ED_FX[c.fx])?ED_FX[c.fx]:"none";
          ctx.filter=fl;
          var dw=W*sc,dh=H*sc;
          try{ctx.drawImage(drawEl,(W-dw)/2+dx,(H-dh)/2,dw,dh)}catch(e){}
          ctx.filter="none";
          if(c.transition==="flash"&&trP<1){ctx.fillStyle="rgba(255,255,255,"+((1-trP)*0.85).toFixed(2)+")";ctx.fillRect(0,0,W,H)}
          if(c.mask==="vignette"){
            var gr=ctx.createRadialGradient(W/2,H/2,Math.min(W,H)*0.25,W/2,H/2,Math.max(W,H)*0.65);
            gr.addColorStop(0,"rgba(0,0,0,0)");gr.addColorStop(1,"rgba(0,0,0,.82)");
            ctx.fillStyle=gr;ctx.fillRect(0,0,W,H);
          }
        }
        ctx.restore();
        requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    });

    clipStopPlayback();
    rec.stop();
    var blob=await doneP;
    var dlUrl=URL.createObjectURL(blob);
    var a=document.createElement("a");a.href=dlUrl;a.download="ai-clipper-export.webm";a.click();
    setTimeout(function(){try{URL.revokeObjectURL(dlUrl)}catch(e){}},4000);
    toast("Exported ai-clipper-export.webm!");
  }catch(err){
    toast("Export error: "+(err&&err.message?err.message:String(err)));
  }finally{
    CL.exporting=false;
    if(btn){btn.disabled=false;btn.textContent="Export"}
  }
}

function initClipperPage(){
  if(!CL.bound){
    CL.bound=true;
    var on=function(id,fn){var el=document.getElementById(id);if(el)el.onclick=fn};

    on("clCloseBtn",function(){showAppPage("home")});
    on("clAddMediaBtn",function(){var f=document.getElementById("clMediaFileInp");if(f)f.click()});
    on("clAddMusicBtn",function(){var f=document.getElementById("clAudioFileInp");if(f)f.click()});
    on("clAddLinkBtn",clOpenLinkImportModal);

    var mInp=document.getElementById("clMediaFileInp");
    if(mInp)mInp.onchange=function(){if(mInp.files&&mInp.files.length)clAddMediaFiles(mInp.files);mInp.value=""};
    var aInp=document.getElementById("clAudioFileInp");
    if(aInp)aInp.onchange=function(){if(aInp.files&&aInp.files[0])clAddAudioFile(aInp.files[0]);aInp.value=""};

    // Style presets
    var sRow=document.getElementById("clStyleRow");
    if(sRow){
      sRow.addEventListener("click",function(e){
        var b=e.target&&e.target.closest?e.target.closest(".clStyleBtn"):null;
        if(!b)return;
        CL.stylePreset=b.getAttribute("data-style")||"customize";
        sRow.querySelectorAll(".clStyleBtn").forEach(function(el){el.classList.toggle("active",el===b)});
      });
    }

    // 2-column picker rows (Duration, Edit style, Aspect)
    on("clDurRowBtn",function(){
      clOpenPickerSheet("Duration",["Auto","0–30s","30s–1min","1min+","3min+","5min+"],CL.durationPref,function(v){CL.durationPref=v;clSyncSetupPrefsUI()});
    });
    on("clEditStyleRowBtn",function(){
      clOpenPickerSheet("Edit style",["Auto","Chronological","Story-driven","Speech-based"],CL.editStyle,function(v){CL.editStyle=v;clSyncSetupPrefsUI()});
    });
    on("clAspectRowBtn",function(){
      clOpenPickerSheet("Aspect / Crop",["Auto","16:9","9:16","1:1","4:5"],CL.aspect,function(v){CL.aspect=v;clSyncSetupPrefsUI()});
    });
    on("clAutoArrangeSw",function(){
      CL.autoArrange=!CL.autoArrange;
      clSyncSetupPrefsUI();
    });

    // Feature chips
    var fRow=document.getElementById("clFeatRow");
    if(fRow){
      fRow.addEventListener("click",function(e){
        var b=e.target&&e.target.closest?e.target.closest(".clFeatChip"):null;
        if(!b)return;
        var k=b.getAttribute("data-feat");if(!k)return;
        CL.features[k]=!CL.features[k];
        b.classList.toggle("on",!!CL.features[k]);
      });
    }

    // Sheet dismiss
    on("clSheetDoneBtn",function(){var b=document.getElementById("clSheetBack");if(b)b.classList.add("hidden")});
    var sBack=document.getElementById("clSheetBack");
    if(sBack)sBack.addEventListener("click",function(e){if(e.target===sBack)sBack.classList.add("hidden")});

    // Get clips CTA
    on("clGetClipsBtn",runClipperAnalysis);
    on("clAnalyzeBackBtn",function(){
      CL.analyzeAbort=true;
      if(CL.analyzeTimer){clearInterval(CL.analyzeTimer);CL.analyzeTimer=0}
      clSetStage("setup");
    });

    // Editor top bar + "Leave now?" dialog (Screenshot 5)
    on("clEdBackBtn",function(){
      clipStopPlayback();
      if(CL.dirty){
        var lb=document.getElementById("clLeaveBack");
        if(lb)lb.classList.remove("hidden");
      }else{
        clSetStage("setup");
      }
    });
    on("clLeaveCancelBtn",function(){var lb=document.getElementById("clLeaveBack");if(lb)lb.classList.add("hidden")});
    on("clLeaveConfirmBtn",function(){
      var lb=document.getElementById("clLeaveBack");if(lb)lb.classList.add("hidden");
      CL.dirty=false;clSetStage("setup");
    });
    on("clSaveTimelineBtn",clSaveToTimeline);
    on("clExportBtn",clExportWebM);

    // Playback & Drawer controls
    on("clPlayBtn",clTogglePlay);
    on("clTrimPlayBtn",clTogglePlay);
    on("clUndoBtn",clUndo);
    on("clRedoBtn",clRedo);
    on("clEditToggleBtn",function(){
      CL.drawerOpen=!CL.drawerOpen;
      clRenderEditorAll();
      setTimeout(clSizeStage,30);
    });
    var progTrack=document.getElementById("clProgTrack");
    if(progTrack)progTrack.addEventListener("click",function(e){
      var r=progTrack.getBoundingClientRect();
      var frac=Math.max(0,Math.min(1,(e.clientX-r.left)/Math.max(1,r.width)));
      clRenderStageAt(frac*clTotalDur(),true);
    });

    // Per-clip selectors (Mask, Transition, Effect, Speed, Crop)
    var bindSel=function(id,prop,isNum){
      var el=document.getElementById(id);
      if(!el)return;
      el.onchange=function(){
        var c=CL.clips[CL.selIdx];if(!c)return;
        c[prop]=isNum?(+el.value||1):el.value;
        clPushHist();
        clRenderClipStrip();
        clRenderTrimUI();
        clRenderStageAt(CL.playTime,true);
      };
    };
    bindSel("clMaskSel","mask",false);
    bindSel("clTransSel","transition",false);
    bindSel("clFxSel","fx",false);
    bindSel("clSpeedSel","speed",true);
    bindSel("clCropSel","scale",true);

    // Clip actions: Move Left, Move Right, Duplicate, Split, Delete
    on("clMoveLeftBtn",function(){
      if(CL.selIdx<=0)return;
      var tmp=CL.clips[CL.selIdx-1];CL.clips[CL.selIdx-1]=CL.clips[CL.selIdx];CL.clips[CL.selIdx]=tmp;
      CL.selIdx--;clPushHist();clSelectClip(CL.selIdx,true);
    });
    on("clMoveRightBtn",function(){
      if(CL.selIdx>=CL.clips.length-1)return;
      var tmp=CL.clips[CL.selIdx+1];CL.clips[CL.selIdx+1]=CL.clips[CL.selIdx];CL.clips[CL.selIdx]=tmp;
      CL.selIdx++;clPushHist();clSelectClip(CL.selIdx,true);
    });
    on("clDupClipBtn",function(){
      var c=CL.clips[CL.selIdx];if(!c)return;
      var copy=JSON.parse(JSON.stringify(c));copy.id=uid();copy.title=(c.title||"Clip")+" (2)";
      CL.clips.splice(CL.selIdx+1,0,copy);
      CL.selIdx++;clPushHist();clSelectClip(CL.selIdx,true);toast("Clip duplicated");
    });
    on("clSplitClipBtn",function(){
      var c=CL.clips[CL.selIdx];if(!c)return;
      var span=(+c.trimEnd||3)-(+c.trimStart||0);
      if(span<0.9){toast("Clip is too short to split");return}
      var mid=Math.round(((+c.trimStart||0)+span/2)*100)/100;
      var right=JSON.parse(JSON.stringify(c));
      right.id=uid();right.title=(c.title||"Clip")+" B";right.trimStart=mid;
      c.trimEnd=mid;
      CL.clips.splice(CL.selIdx+1,0,right);
      clPushHist();clSelectClip(CL.selIdx+1,true);toast("Clip split into two");
    });
    on("clDelClipBtn",function(){
      if(CL.clips.length<=1){toast("At least 1 clip is required");return}
      CL.clips.splice(CL.selIdx,1);
      CL.selIdx=Math.min(CL.selIdx,CL.clips.length-1);
      clPushHist();clSelectClip(CL.selIdx,true);toast("Clip deleted");
    });

    // Interactive draggable yellow Left & Right trim handles on the filmstrip!
    var trimWrap=document.getElementById("clFilmstripWrap");
    var startTrimDrag=function(side,ev){
      ev.preventDefault();ev.stopPropagation();
      var c=CL.clips[CL.selIdx];if(!c||!trimWrap)return;
      var src=clSourceById(c.sourceId);if(!src)return;
      clipStopPlayback();
      var maxD=Math.max(1,+src.duration||5);
      var rect=trimWrap.getBoundingClientRect();
      var onMove=function(e){
        var frac=Math.max(0,Math.min(1,(e.clientX-rect.left)/Math.max(1,rect.width)));
        var sec=Math.round(frac*maxD*100)/100;
        if(side==="l"){
          c.trimStart=Math.max(0,Math.min(c.trimEnd-0.4,sec));
        }else{
          c.trimEnd=Math.min(maxD,Math.max(c.trimStart+0.4,sec));
        }
        clRenderTrimUI();
        clRenderClipStrip();
        var rg=clClipTimeRange(CL.selIdx);
        clRenderStageAt(side==="l"?rg.start:Math.max(rg.start,rg.end-0.05),true);
      };
      var onUp=function(){
        window.removeEventListener("pointermove",onMove);
        window.removeEventListener("pointerup",onUp);
        clPushHist();
      };
      window.addEventListener("pointermove",onMove);
      window.addEventListener("pointerup",onUp);
    };
    var hL=document.getElementById("clTrimHandleL");
    var hR=document.getElementById("clTrimHandleR");
    if(hL)hL.addEventListener("pointerdown",function(e){startTrimDrag("l",e)});
    if(hR)hR.addEventListener("pointerdown",function(e){startTrimDrag("r",e)});

    window.addEventListener("resize",function(){if(appPage==="clipper"&&CL.stage==="editor")clSizeStage()});
    paintIcons(document.getElementById("clipperPage"));
  }
  clSyncSetupPrefsUI();
  clRenderSourcesUI();
  if(CL.stage==="editor"){clSizeStage();clRenderEditorAll()}
  else if(CL.stage==="analyzing")clSetStage("setup");
}

/* nav wiring */
sideHomeBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("home")};
mHomeBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("home")};
sideTrashBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("trash")};
mTrashBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("trash")};
sideSettingsBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("ai")};
mSettingsBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("ai")};
sideNewBtn.onclick=newProject;mNewBtn.onclick=newProject;document.getElementById("hmCreateBtn").onclick=newProject;document.getElementById("hmSearchBtn").onclick=function(){var r=document.getElementById("hmSearchRow");if(!r)return;r.classList.toggle("hidden");if(!r.classList.contains("hidden")){var i=document.getElementById("searchInputEl");if(i)i.focus()}};searchInputEl.oninput=function(){renderProjects()};document.getElementById("hmBellBtn").onclick=function(e){if(e)e.stopPropagation();bellMenu(this)};document.getElementById("hmToolVideo").onclick=openVideoGeneratorModal;document.getElementById("hmToolPoster").onclick=posterFlow;document.getElementById("hmToolCaptions").onclick=captionFlow;document.getElementById("hmToolMore").onclick=function(e){if(e)e.stopPropagation();openMenu(this,[{head:"Tools"},{items:[{icon:"split",label:"AI Clipper",onClick:clipperFlow}]}])};document.getElementById("hmFolderMore").onclick=function(){openFilterModal()};document.getElementById("hmRecentMore").onclick=function(){recentAll=!recentAll;renderProjects()};document.getElementById("hmThemeBtn").onclick=function(){applyTheme(appTheme()==="light"?"dark":"light")};
var sideDocsEl=document.getElementById("sideDocsBtn");if(sideDocsEl)sideDocsEl.onclick=function(){if(activeId)goHomeAll2();showAppPage("docs")};
var docsBackEl=document.getElementById("docsBackBtn");if(docsBackEl)docsBackEl.onclick=function(){showAppPage("home")};
var docsAboutEl=document.getElementById("docsGoAboutBtn");if(docsAboutEl)docsAboutEl.onclick=function(){showAppPage("about")};
var docsAiEl=document.getElementById("docsGoAiBtn");if(docsAiEl)docsAiEl.onclick=function(){showAppPage("ai")};
var aboutDocsEl=document.getElementById("aboutOpenDocsBtn");if(aboutDocsEl)aboutDocsEl.onclick=function(){showAppPage("docs")};
sideAboutBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("about")};
mAboutBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("about")};
mDocsBtn.onclick=function(){if(activeId)goHomeAll2();showAppPage("docs")};
trashBackBtn.onclick=function(){showAppPage("home")};
trashSearchEl.oninput=function(){trashQuery=trashSearchEl.value;renderTrash()};
emptyTrashBtn.onclick=async function(){if(!DB.projects.some(function(p){return p.trashed}))return;if(await askConfirm("Empty trash?","Permanently delete all trashed projects.","Empty")){var rem=[];DB.projects.forEach(function(p){if(p.trashed)rem=rem.concat(collectProjectMediaIds(p))});DB.projects=DB.projects.filter(function(p){return!p.trashed});save();cleanupUnusedMediaBlobs(rem);renderTrash()}};
globalTokensEl.oninput=function(){globalTokensVal.textContent=globalTokensEl.value};
globalTempEl.oninput=function(){globalTempVal.textContent=globalTempEl.value};
globalSaveBtn.onclick=function(){
  var _k=document.getElementById("globalApiKeyEl");if(_k)setGeminiApiKey(_k.value);
  DB.global.imageModel=document.getElementById("globalImageModelEl").value||"default";
  DB.global.ttsModel=document.getElementById("globalTtsModelEl").value||"default";
  DB.global.voice=document.getElementById("globalVoiceEl").value||"default";
  DB.global.tokens=+globalTokensEl.value||2048;
  DB.global.temp=+globalTempEl.value||0.7;
  DB.global.system=globalSystemEl.value;
  var gc=document.getElementById("globalConfirmEl");
  if(gc)DB.global.confirmManual=!!gc.checked;
  save();toast("AI defaults saved");
};
var globalResetBtn=document.getElementById("globalResetBtn");
if(globalResetBtn)globalResetBtn.onclick=function(){
  DB.global=defaultGlobal();
  save();
  renderAIPage();
  toast("AI defaults reset to Generative API defaults");
};
globalBackBtn.onclick=function(){showAppPage("home")};
function buildSingleFileHtml(){
  var clone=document.documentElement.cloneNode(true);
  ["dropdownRootEl","modalRootEl","previewModalRootEl","toastEl","stagingEl","messagesEl","chatSettingsPopEl","edStage","edLanes","edTrackRail","edRuler","clSourcesRowEl","clStripEl","clInspectBodyEl"].forEach(function(id){
    var el=clone.querySelector("#"+id);if(el)el.innerHTML="";
  });
  ["trashPage","aiSettingsPage","posterPage","captionsPage","clipperPage","docsPage","aboutPage","workspaceViewEl","wsMobileTabsEl"].forEach(function(id){
    var el=clone.querySelector("#"+id);if(el)el.classList.add("hidden");
  });
  ["homeViewEl","homePage","mobileTabsEl"].forEach(function(id){
    var el=clone.querySelector("#"+id);if(el)el.classList.remove("hidden");
  });
  clone.querySelectorAll("[data-icon]").forEach(function(el){el.removeAttribute("data-done");el.innerHTML=""});
  return "<!DOCTYPE html>\n"+clone.outerHTML;
}
function downloadSingleFileHtml(){
  try{
    var html=buildSingleFileHtml();
    var blob=new Blob([html],{type:"text/html;charset=utf-8"});
    var u=URL.createObjectURL(blob);
    var a=document.createElement("a");
    a.href=u;a.download="ai-video-studio-standalone.html";
    document.body.appendChild(a);a.click();document.body.removeChild(a);
    setTimeout(function(){URL.revokeObjectURL(u)},1500);
    toast("Exported complete single-file HTML (ready for Gemini Canvas or offline use)");
  }catch(e){
    toast("Export error: "+(e&&e.message?e.message:String(e)));
  }
}
window.__exportSingleFile=buildSingleFileHtml;
if(!DB.projects.length)DB.projects.unshift({id:uid(),name:"Launch trailer",folder:"General",created:now(),updated:now(),trashed:false,messages:[],media:[],scripts:[],ai:{},web:false,editor:{clips:[],sel:null,aspect:"16:9"}});
paintIcons(document);
if(DB.lastProjectId&&getP(DB.lastProjectId)&&!getP(DB.lastProjectId).trashed){
  openProject(DB.lastProjectId);
}else{
  showAppPage("home");
}
window.__app={get activeId(){return activeId},DB:DB,openProject:openProject,AI:AI,showAppPage:showAppPage,openProfile:openProfile,openProfileModal:openProfileModal,renderProfilePage:renderProfilePage,saveScript:saveScript,getScriptById:getScriptById,ensureScripts:ensureScripts,openScriptsPage:openScriptsPage};
window.Cloud=Cloud;window.copyText=copyText;
try{var _cb=Cloud.boot();if(_cb&&_cb.catch)_cb.catch(function(){})}catch(e){}
})();