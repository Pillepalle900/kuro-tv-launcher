(function () {
  "use strict";

  var ALLOWED_IMAGES = {
    "assets/home-dock.png": true,
    "assets/quick-menu.png": true,
    "assets/settings.png": true
  };

  function setupCopyButtons() {
    var buttons = document.querySelectorAll("[data-copy-target]");
    for (var i = 0; i < buttons.length; i++) {
      buttons[i].addEventListener("click", handleCopyClick);
    }
  }

  function handleCopyClick(event) {
    var btn = event.currentTarget;
    var targetId = btn.getAttribute("data-copy-target");
    if (!targetId) return;
    var el = document.getElementById(targetId);
    if (!el) return;
    var text = el.textContent || "";
    if (!text) return;

    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () {
        flashCopied(btn);
      }, function () {
        fallbackCopy(text, btn);
      });
    } else {
      fallbackCopy(text, btn);
    }
  }

  function fallbackCopy(text, btn) {
    var ta = document.createElement("textarea");
    ta.value = text;
    ta.setAttribute("readonly", "readonly");
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try {
      document.execCommand("copy");
      flashCopied(btn);
    } finally {
      document.body.removeChild(ta);
    }
  }

  function flashCopied(btn) {
    var original = btn.textContent;
    btn.textContent = "Kopiert";
    window.setTimeout(function () {
      btn.textContent = original;
    }, 1800);
  }

  function setupTutorialTabs() {
    var tabButtons = document.querySelectorAll("[data-tab]");
    for (var i = 0; i < tabButtons.length; i++) {
      tabButtons[i].addEventListener("click", function (event) {
        var btn = event.currentTarget;
        var targetPanelId = btn.getAttribute("data-tab");
        if (!targetPanelId) return;

        for (var j = 0; j < tabButtons.length; j++) {
          var active = tabButtons[j] === btn;
          tabButtons[j].classList.toggle("is-active", active);
          tabButtons[j].setAttribute("aria-selected", active ? "true" : "false");
        }

        var panels = document.querySelectorAll(".tab-panel");
        for (var k = 0; k < panels.length; k++) {
          panels[k].classList.toggle("is-active", panels[k].id === targetPanelId);
        }
      });
    }
  }

  function setupPreviewTabs() {
    var previewImg = document.getElementById("tv-preview-img");
    var captionEl = document.getElementById("tv-preview-caption");
    if (!previewImg) return;
    var buttons = document.querySelectorAll("[data-preview-src]");
    for (var i = 0; i < buttons.length; i++) {
      buttons[i].addEventListener("click", function (event) {
        var btn = event.currentTarget;
        var src = btn.getAttribute("data-preview-src");
        var alt = btn.getAttribute("data-preview-alt");
        var caption = btn.getAttribute("data-preview-caption");
        if (!src || !ALLOWED_IMAGES[src]) return;

        previewImg.setAttribute("src", src);
        if (alt) previewImg.setAttribute("alt", alt);
        if (captionEl && caption) captionEl.textContent = caption;

        for (var j = 0; j < buttons.length; j++) {
          var active = buttons[j] === btn;
          buttons[j].classList.toggle("is-active", active);
          buttons[j].setAttribute("aria-selected", active ? "true" : "false");
        }
      });
    }
  }

  document.addEventListener("DOMContentLoaded", function () {
    setupCopyButtons();
    setupTutorialTabs();
    setupPreviewTabs();
  });
})();
