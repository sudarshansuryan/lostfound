/* ===== Visual effects: typewriter, floating emojis, count-up, scroll reveal, tilt, confetti, AI match demo ===== */
document.documentElement.classList.add("js");

(function () {
    const reduce = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    const CAT_EMOJI = {
        "Phone": "📱", "Wallet": "👛", "Keys": "🔑", "Bag": "🎒", "Documents / ID": "🪪",
        "Laptop / Electronics": "💻", "Jewellery": "💍", "Clothing": "👕", "Books": "📚", "Pet": "🐶", "Other": "📦"
    };

    /* ---- Thin colourful scroll progress bar at the top ---- */
    function initProgress() {
        const bar = document.createElement("div");
        bar.className = "scroll-progress";
        document.body.appendChild(bar);
        const update = () => {
            const h = document.documentElement;
            const max = h.scrollHeight - h.clientHeight;
            bar.style.width = (max > 0 ? (h.scrollTop / max) * 100 : 0) + "%";
        };
        window.addEventListener("scroll", update, { passive: true });
        update();
    }

    /* ---- Elements with class "reveal" fade/slide in when scrolled into view ---- */
    function initReveal() {
        const els = document.querySelectorAll(".reveal:not(.in)");
        if (!("IntersectionObserver" in window) || reduce) { els.forEach(e => e.classList.add("in")); return; }
        const io = new IntersectionObserver((entries) => {
            entries.forEach(en => {
                if (en.isIntersecting) { en.target.classList.add("in"); io.unobserve(en.target); }
            });
        }, { threshold: 0.12 });
        els.forEach(e => io.observe(e));
    }

    /* ---- Numbers that count up ---- */
    window.countUp = function (el, target, ms) {
        ms = ms || 1300;
        target = Number(target) || 0;
        if (reduce || target === 0) { el.textContent = target; return; }
        const t0 = performance.now();
        const step = (t) => {
            const p = Math.min(1, (t - t0) / ms);
            el.textContent = Math.round(target * (1 - Math.pow(1 - p, 3)));
            if (p < 1) requestAnimationFrame(step);
        };
        requestAnimationFrame(step);
    };

    /* ---- Typewriter that cycles through words ---- */
    window.typewriter = function (el, words) {
        if (reduce) { el.textContent = words[0]; return; }
        let w = 0, i = 0, deleting = false;
        const tick = () => {
            const word = words[w];
            el.textContent = word.slice(0, i);
            if (!deleting && i === word.length) { deleting = true; return setTimeout(tick, 1500); }
            if (deleting && i === 0) { deleting = false; w = (w + 1) % words.length; return setTimeout(tick, 350); }
            i += deleting ? -1 : 1;
            setTimeout(tick, deleting ? 45 : 95);
        };
        tick();
    };

    /* ---- Floating emojis with mouse parallax ---- */
    window.floatEmojis = function (container, list) {
        const isBody = container === document.body;
        const layer = document.createElement("div");
        layer.className = "float-layer" + (isBody ? " fixed" : "");
        list.forEach((emoji, i) => {
            const s = document.createElement("span");
            s.className = "float-emoji";
            s.textContent = emoji;
            // keep the middle free for text: alternate between the left and right edge
            s.style.left = (i % 2 === 0 ? 2 + Math.random() * 16 : 80 + Math.random() * 14).toFixed(1) + "%";
            s.style.top = (6 + Math.random() * 80).toFixed(1) + "%";
            s.style.fontSize = (1.7 + Math.random() * 1.7).toFixed(2) + "rem";
            s.style.animationDelay = (-Math.random() * 8).toFixed(1) + "s";
            s.style.animationDuration = (7 + Math.random() * 6).toFixed(1) + "s";
            s.dataset.depth = (0.4 + Math.random() * 1.3).toFixed(2);
            layer.appendChild(s);
        });
        container.prepend(layer);
        if (reduce) return;
        container.addEventListener("mousemove", (e) => {
            const r = isBody
                ? { left: 0, top: 0, width: window.innerWidth, height: window.innerHeight }
                : container.getBoundingClientRect();
            const x = (e.clientX - r.left) / r.width - 0.5;
            const y = (e.clientY - r.top) / r.height - 0.5;
            layer.querySelectorAll(".float-emoji").forEach(s => {
                const d = Number(s.dataset.depth);
                s.style.translate = (-x * 30 * d).toFixed(1) + "px " + (-y * 30 * d).toFixed(1) + "px";
            });
            container.style.setProperty("--mx", ((x + 0.5) * 100).toFixed(1) + "%");
            container.style.setProperty("--my", ((y + 0.5) * 100).toFixed(1) + "%");
        });
    };

    /* ---- 3D tilt on hover ---- */
    function initTilt(selector) {
        if (reduce) return;
        document.querySelectorAll(selector).forEach(card => {
            card.addEventListener("mousemove", (e) => {
                const r = card.getBoundingClientRect();
                const x = (e.clientX - r.left) / r.width - 0.5;
                const y = (e.clientY - r.top) / r.height - 0.5;
                card.style.transform = "perspective(700px) rotateX(" + (-y * 12).toFixed(2) + "deg) rotateY(" +
                    (x * 14).toFixed(2) + "deg) translateY(-6px)";
                card.style.setProperty("--gx", ((x + 0.5) * 100).toFixed(0) + "%");
                card.style.setProperty("--gy", ((y + 0.5) * 100).toFixed(0) + "%");
            });
            card.addEventListener("mouseleave", () => { card.style.transform = ""; });
        });
    }

    /* ---- Confetti burst ---- */
    window.confetti = function (x, y) {
        if (reduce) return;
        const colors = ["#4f46e5", "#ec4899", "#f59e0b", "#10b981", "#0ea5e9", "#ef4444"];
        for (let i = 0; i < 36; i++) {
            const p = document.createElement("i");
            p.className = "confetti";
            p.style.left = x + "px";
            p.style.top = y + "px";
            p.style.background = colors[i % colors.length];
            document.body.appendChild(p);
            const angle = Math.random() * Math.PI * 2;
            const dist = 70 + Math.random() * 150;
            const dx = Math.cos(angle) * dist;
            const dy = Math.sin(angle) * dist - 70;
            const anim = p.animate([
                { transform: "translate(0,0) rotate(0deg)", opacity: 1 },
                { transform: "translate(" + dx + "px," + (dy + 150) + "px) rotate(" + Math.round(Math.random() * 720) + "deg)", opacity: 0 }
            ], { duration: 900 + Math.random() * 600, easing: "cubic-bezier(.2,.7,.3,1)" });
            anim.onfinish = () => p.remove();
        }
    };

    /* ---- Click a team card = confetti ---- */
    function initTeamFun() {
        document.querySelectorAll(".team-row").forEach(row => {
            row.addEventListener("click", (e) => {
                if (e.target.closest(".team-card")) window.confetti(e.clientX, e.clientY);
            });
        });
    }

    /* ---- Scrolling ribbon of categories (links to the browse page) ---- */
    window.buildMarquee = function (el) {
        const chips = CATEGORIES.map(c =>
            '<a class="chip" href="/items.html?category=' + encodeURIComponent(c) + '">' +
            '<span class="chip-emoji">' + (CAT_EMOJI[c] || "📦") + '</span>' + esc(c) + '</a>').join("");
        el.innerHTML = chips + chips;      // twice => seamless loop
    };

    /* ---- Live "AI match" demo: two reports get compared and a score counts up ---- */
    window.matchDemo = function () {
        const stage = document.querySelector(".demo-stage");
        if (!stage) return;
        const arc = stage.querySelector("#demo-arc");
        const num = stage.querySelector("#demo-num");
        const checks = Array.from(stage.querySelectorAll(".demo-checks li"));
        const C = 2 * Math.PI * 52;
        const target = 94;
        arc.style.strokeDasharray = C;

        function setFinal() {
            arc.style.strokeDashoffset = C * (1 - target / 100);
            num.textContent = target;
            checks.forEach(li => li.classList.add("on"));
            stage.classList.add("matched");
        }
        function reset() {
            arc.style.strokeDashoffset = C;
            num.textContent = 0;
            checks.forEach(li => li.classList.remove("on"));
            stage.classList.remove("matched");
        }
        function run() {
            reset();
            stage.classList.add("scanning");
            checks.forEach((li, i) => setTimeout(() => li.classList.add("on"), 800 + i * 700));
            const start = performance.now() + 500, dur = 3000;
            const step = (t) => {
                const p = Math.max(0, Math.min(1, (t - start) / dur));
                const e = 1 - Math.pow(1 - p, 3);
                num.textContent = Math.round(target * e);
                arc.style.strokeDashoffset = C * (1 - (target / 100) * e);
                if (p < 1) { requestAnimationFrame(step); return; }
                stage.classList.remove("scanning");
                stage.classList.add("matched");
                const r = stage.getBoundingClientRect();
                window.confetti(r.left + r.width / 2, r.top + r.height / 2);
                setTimeout(run, 4500);          // loop forever
            };
            requestAnimationFrame(step);
        }

        if (reduce) { setFinal(); return; }
        reset();
        if (!("IntersectionObserver" in window)) { run(); return; }
        const io = new IntersectionObserver((entries) => {
            if (entries[0].isIntersecting) { io.disconnect(); run(); }
        }, { threshold: 0.35 });
        io.observe(stage);
    };

    /* ---- Call once at the end of a page ---- */
    window.fxInit = function () {
        initProgress();
        initReveal();
        initTilt(".team-card, .feature-card, .step-card");
        initTeamFun();
    };
})();
