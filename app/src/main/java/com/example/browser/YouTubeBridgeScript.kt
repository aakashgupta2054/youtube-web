package com.example.browser

object YouTubeBridgeScript {

  fun buildInitScript(adBlockEnabled: Boolean): String =
    """
    (function() {
      var initialAdBlock = $adBlockEnabled;
      try {
        if (window.AndroidMediaBridge && typeof window.AndroidMediaBridge.isAdBlockEnabled === 'function') {
          initialAdBlock = !!window.AndroidMediaBridge.isAdBlockEnabled();
        }
      } catch (e) {}
      window.__tubeWaveAdBlockEnabled = initialAdBlock;
      if (window.__tubeWaveInstalled) {
        if (window.__tubeWaveApplyAdBlockStyle) window.__tubeWaveApplyAdBlockStyle();
        if (window.__tubeWaveApplyResponsiveStyle) window.__tubeWaveApplyResponsiveStyle();
        return;
      }
      window.__tubeWaveInstalled = true;
      window.__tubeWaveNativePaused = false;
      window.__tubeWaveUserPaused = false;
      window.__tubeWaveUserGestureAt = 0;
      window.__tubeWaveLastPlayerPauseTapAt = 0;
      window.__tubeWaveSyntheticActionAt = 0;
      window.__tubeWaveWasAdPlaying = false;
      window.__tubeWaveAdEndedAt = 0;
      window.__tubeWaveAdActiveSince = 0;
      window.__tubeWaveAdNoticeShown = false;
      window.__tubeWaveLastAdSeekAt = 0;
      window.__tubeWaveObservedVideo = null;
      window.__tubeWaveSavedMuted = null;
      window.__tubeWaveLastBotReportKey = '';
      window.__tubeWaveQualityDoneKey = '';
      window.__tubeWaveQualityTargetKey = '';
      window.__tubeWaveManualQualityKey = '';
      window.__tubeWaveLastQualitySetAt = 0;
      var isTopFrame = false;
      try {
        isTopFrame = (window.self === window.top);
      } catch (e) {
        isTopFrame = false;
      }

      // 0. Responsive viewport safeguard for YouTube & YouTube Music
      window.__tubeWaveApplyResponsiveStyle = function() {
        try {
          var oldYtm = document.getElementById('tubewave-ytm-light-style');
          if (oldYtm) oldYtm.remove();
          if (document.getElementById('tubewave-responsive-style')) return;
          var parent = document.head || document.documentElement;
          if (!parent) return;
          var style = document.createElement('style');
          style.id = 'tubewave-responsive-style';
          style.textContent = [
            'html, body {',
            '  max-width: 100vw !important;',
            '  overflow-x: clip !important;',
            '}',
            'ytm-app, ytmusic-app {',
            '  max-width: 100% !important;',
            '}'
          ].join('\n');
          parent.appendChild(style);
        } catch (e) {}
      };
      window.__tubeWaveApplyResponsiveStyle();

      // 1. Reduce WebView/automation fingerprints
      try {
        Object.defineProperty(navigator, 'webdriver', {
          configurable: true,
          get: function() { return false; }
        });
      } catch (e) {}
      try {
        if (!window.chrome) {
          window.chrome = { runtime: {}, loadTimes: function(){}, csi: function(){} };
        }
      } catch (e) {}

      // 2. Spoof Page Visibility API for seamless background playback
      try {
        Object.defineProperty(document, 'hidden', {
          configurable: true,
          get: function() { return false; }
        });
        Object.defineProperty(document, 'visibilityState', {
          configurable: true,
          get: function() { return 'visible'; }
        });
        Object.defineProperty(document, 'webkitHidden', {
          configurable: true,
          get: function() { return false; }
        });
        Object.defineProperty(document, 'webkitVisibilityState', {
          configurable: true,
          get: function() { return 'visible'; }
        });
      } catch (e) {}

      var stopHiddenEvents = function(event) {
        event.stopImmediatePropagation();
      };
      document.addEventListener('visibilitychange', stopHiddenEvents, true);
      document.addEventListener('webkitvisibilitychange', stopHiddenEvents, true);
      window.addEventListener('pagehide', stopHiddenEvents, true);

      var markGesture = function(event) {
        if (!event || event.isTrusted === false) return;
        if (Date.now() - window.__tubeWaveSyntheticActionAt < 400) return;
        var now = Date.now();
        window.__tubeWaveUserGestureAt = now;
        window.__tubeWaveNativePaused = false;
        window.__tubeWaveUserPaused = false;
        if (isAdCurrentlyPlaying() || isYouTubeFeedPreviewPage()) return;
        try {
          var t = event.target;
          if (event.type === 'keydown') {
            var k = event.key || '';
            if (k === ' ' || k === 'k' || k === 'K' || k === 'MediaPlayPause') {
              window.__tubeWaveLastPlayerPauseTapAt = now;
            }
          } else if (t && t.closest && t.closest('.ytp-settings-menu, .ytp-panel-menu, ytm-bottom-sheet-renderer, .quality-menu-item, [role="menuitemradio"]')) {
            var txt = (t.textContent || '').trim();
            if (/\d{3,4}p|auto|higher picture|data saver/i.test(txt)) {
              var qVid = extractVideoId(location.href) || location.pathname;
              window.__tubeWaveManualQualityKey = qVid;
            }
          } else if (t && t.closest && t.closest('#movie_player, .html5-video-player, ytm-player, .player-controls-middle, #play-pause-button, ytmusic-player-bar, video')) {
            window.__tubeWaveLastPlayerPauseTapAt = now;
          }
        } catch (e) {}
      };
      document.addEventListener('pointerdown', markGesture, true);
      document.addEventListener('touchstart', markGesture, true);
      document.addEventListener('click', markGesture, true);
      document.addEventListener('keydown', markGesture, true);

      // 3. YouTube Ad-Stripping Helpers (ytInitialPlayerResponse, ytInitialData, JSON.parse, fetch, XHR)
      function isAdRendererItem(item) {
        return !!(item && typeof item === 'object' && (
          item.adSlotRenderer ||
          item.promotedSparklesWebRenderer ||
          item.promotedSparklesTextSearchRenderer ||
          item.promotedVideoRenderer ||
          item.compactPromotedVideoRenderer ||
          item.compactPromotedItemRenderer ||
          item.inFeedAdLayoutRenderer ||
          item.actionCompanionAdRenderer ||
          item.bannerPromoRenderer ||
          item.brandVideoSingletonRenderer ||
          item.carouselAdRenderer ||
          item.displayAdRenderer ||
          item.statementBannerRenderer ||
          item.adPlacementRenderer ||
          item.playerBytesAdLayoutRenderer ||
          item.instreamAdPlayerOverlayRenderer ||
          item.linearAdSequenceRenderer ||
          item.feedAdMetadataViewModel
        ));
      }

      function stripYouTubeAds(obj, depth) {
        if (!obj || typeof obj !== 'object') return obj;
        var d = depth || 0;
        if (d > 10) return obj;
        try {
          if (Array.isArray(obj)) {
            for (var i = obj.length - 1; i >= 0; i--) {
              var item = obj[i];
              if (isAdRendererItem(item)) {
                obj.splice(i, 1);
              } else {
                stripYouTubeAds(item, d + 1);
              }
            }
            return obj;
          }
          if (Object.prototype.hasOwnProperty.call(obj, 'adPlacements')) delete obj.adPlacements;
          if (Object.prototype.hasOwnProperty.call(obj, 'playerAds')) delete obj.playerAds;
          if (Object.prototype.hasOwnProperty.call(obj, 'adSlots')) delete obj.adSlots;
          if (obj.adBreakHeartbeatParams) delete obj.adBreakHeartbeatParams;
          if (obj.adBreakParams) delete obj.adBreakParams;
          if (obj.playerLegacyDesktopWatchAdsRenderer) delete obj.playerLegacyDesktopWatchAdsRenderer;
          if (obj.adInfoRenderer) delete obj.adInfoRenderer;
          if (obj.auxiliaryUi && obj.auxiliaryUi.messageRenderers) {
            if (obj.auxiliaryUi.messageRenderers.bkaEnforcementMessageViewModel) {
              delete obj.auxiliaryUi.messageRenderers.bkaEnforcementMessageViewModel;
            }
            if (obj.auxiliaryUi.messageRenderers.enforcementMessageViewModel) {
              delete obj.auxiliaryUi.messageRenderers.enforcementMessageViewModel;
            }
          }
          var keys = Object.keys(obj);
          for (var k = 0; k < keys.length; k++) {
            var key = keys[k];
            if (key === 'streamingData' || key === 'captions' || key === 'storyboards' || key === 'heartbeatParams' || key === 'responseContext') continue;
            var child = obj[key];
            if (child && typeof child === 'object') {
              if (isAdRendererItem(child)) {
                delete obj[key];
              } else {
                stripYouTubeAds(child, d + 1);
              }
            }
          }
        } catch (e) {}
        return obj;
      }

      var HEAVY_SKIP_KEYS = {
        streamingData: 1,
        captions: 1,
        storyboards: 1,
        heartbeatParams: 1,
        responseContext: 1,
        videoDetails: 1,
        microformat: 1,
        cards: 1,
        endscreen: 1,
        annotations: 1,
        engagementPanels: 1,
        frameworkUpdates: 1,
        contents: 1,
        playerOverlays: 1
      };

      function stripPlayerAdFieldsFast(obj, depth) {
        if (!obj || typeof obj !== 'object') return obj;
        var d = depth || 0;
        if (d > 4) return obj;
        try {
          if (Array.isArray(obj)) {
            for (var i = 0; i < obj.length; i++) {
              if (obj[i] && typeof obj[i] === 'object') {
                stripPlayerAdFieldsFast(obj[i], d + 1);
              }
            }
            return obj;
          }
          if (Object.prototype.hasOwnProperty.call(obj, 'adPlacements')) delete obj.adPlacements;
          if (Object.prototype.hasOwnProperty.call(obj, 'playerAds')) delete obj.playerAds;
          if (Object.prototype.hasOwnProperty.call(obj, 'adSlots')) delete obj.adSlots;
          if (obj.adBreakHeartbeatParams) delete obj.adBreakHeartbeatParams;
          if (obj.adBreakParams) delete obj.adBreakParams;
          if (obj.playerLegacyDesktopWatchAdsRenderer) delete obj.playerLegacyDesktopWatchAdsRenderer;
          if (obj.adInfoRenderer) delete obj.adInfoRenderer;
          if (obj.auxiliaryUi && obj.auxiliaryUi.messageRenderers) {
            if (obj.auxiliaryUi.messageRenderers.bkaEnforcementMessageViewModel) {
              delete obj.auxiliaryUi.messageRenderers.bkaEnforcementMessageViewModel;
            }
            if (obj.auxiliaryUi.messageRenderers.enforcementMessageViewModel) {
              delete obj.auxiliaryUi.messageRenderers.enforcementMessageViewModel;
            }
          }
          var keys = Object.keys(obj);
          for (var k = 0; k < keys.length; k++) {
            var key = keys[k];
            if (HEAVY_SKIP_KEYS[key]) continue;
            var child = obj[key];
            if (child && typeof child === 'object') {
              stripPlayerAdFieldsFast(child, d + 1);
            }
          }
        } catch (e) {}
        return obj;
      }

      function isYouTubeAdApiUrl(urlStr) {
        if (!urlStr) return false;
        return urlStr.indexOf('/youtubei/v1/player') !== -1 ||
          urlStr.indexOf('/youtubei/v1/next') !== -1 ||
          urlStr.indexOf('/youtubei/v1/get_watch') !== -1;
      }

      function isDirectAdNetworkUrl(urlStr) {
        if (!urlStr) return false;
        return urlStr.indexOf('/youtubei/v1/player/ad_break') !== -1 ||
          urlStr.indexOf('/get_midroll_') !== -1 ||
          urlStr.indexOf('/api/stats/ads') !== -1 ||
          urlStr.indexOf('/pagead/') !== -1 ||
          urlStr.indexOf('/ptracking') !== -1 ||
          urlStr.indexOf('/pcs/activeview') !== -1 ||
          urlStr.indexOf('doubleclick.net') !== -1 ||
          urlStr.indexOf('googlesyndication.com') !== -1 ||
          urlStr.indexOf('googleadservices.com') !== -1 ||
          urlStr.indexOf('imasdk.googleapis.com') !== -1;
      }

      function checkPlayabilityForBotWall(obj) {
        try {
          if (!obj || typeof obj !== 'object') return;
          var ps = obj.playabilityStatus || (obj.playerResponse && obj.playerResponse.playabilityStatus);
          if (!ps) return;
          var status = (ps.status || '').toUpperCase();
          var reason = (ps.reason || '') + ' ' + JSON.stringify(ps.errorScreen || {});
          if (status === 'LOGIN_REQUIRED' && /confirm you.?re not a bot|not a bot/i.test(reason)) {
            reportBotWallOnce();
          }
        } catch (e) {}
      }

      try {
        var _ytInitPlayer = window.ytInitialPlayerResponse;
        if (window.__tubeWaveAdBlockEnabled && _ytInitPlayer && typeof _ytInitPlayer === 'object') {
          stripYouTubeAds(_ytInitPlayer, 0);
        }
        checkPlayabilityForBotWall(_ytInitPlayer);
        Object.defineProperty(window, 'ytInitialPlayerResponse', {
          configurable: true,
          get: function() { return _ytInitPlayer; },
          set: function(val) {
            if (window.__tubeWaveAdBlockEnabled && val && typeof val === 'object') {
              stripYouTubeAds(val, 0);
            }
            checkPlayabilityForBotWall(val);
            _ytInitPlayer = val;
          }
        });
      } catch (e) {}

      try {
        var _ytInitData = window.ytInitialData;
        if (window.__tubeWaveAdBlockEnabled && _ytInitData && typeof _ytInitData === 'object') {
          stripYouTubeAds(_ytInitData, 0);
        }
        Object.defineProperty(window, 'ytInitialData', {
          configurable: true,
          get: function() { return _ytInitData; },
          set: function(val) {
            if (window.__tubeWaveAdBlockEnabled && val && typeof val === 'object') {
              stripYouTubeAds(val, 0);
            }
            _ytInitData = val;
          }
        });
      } catch (e) {}

      // Fast uBlock-style JSON.parse scriptlet: O(1) string pre-check catches inline scripts & multipart /get_watch chunks with zero stall
      try {
        var origJsonParse = JSON.parse;
        JSON.parse = function(text, reviver) {
          var parsed = origJsonParse.apply(this, arguments);
          if (
            window.__tubeWaveAdBlockEnabled &&
            typeof text === 'string' &&
            parsed && typeof parsed === 'object' &&
            (text.indexOf('"adPlacements"') !== -1 ||
              text.indexOf('"playerAds"') !== -1 ||
              text.indexOf('"adSlots"') !== -1 ||
              text.indexOf('"adBreakParams"') !== -1 ||
              text.indexOf('"adBreakHeartbeatParams"') !== -1 ||
              text.indexOf('"bkaEnforcementMessageViewModel"') !== -1 ||
              text.indexOf('"enforcementMessageViewModel"') !== -1)
          ) {
            stripPlayerAdFieldsFast(parsed, 0);
          }
          return parsed;
        };
      } catch (e) {}

      try {
        if (window.Response && Response.prototype && Response.prototype.json) {
          var origRespJson = Response.prototype.json;
          Response.prototype.json = function() {
            return origRespJson.apply(this, arguments).then(function(data) {
              if (window.__tubeWaveAdBlockEnabled && data && typeof data === 'object') {
                stripPlayerAdFieldsFast(data, 0);
              }
              return data;
            });
          };
        }
      } catch (e) {}

      try {
        if (navigator && typeof navigator.sendBeacon === 'function') {
          var origSendBeacon = navigator.sendBeacon.bind(navigator);
          navigator.sendBeacon = function(url, data) {
            if (window.__tubeWaveAdBlockEnabled && typeof url === 'string' && isDirectAdNetworkUrl(url)) {
              return true;
            }
            return origSendBeacon(url, data);
          };
        }
      } catch (e) {}

      if (window.fetch) {
        var origFetch = window.fetch;
        window.fetch = function(input, init) {
          var urlStr = '';
          try {
            urlStr = typeof input === 'string' ? input : (input && input.url ? input.url : '');
          } catch (e) {}
          if (window.__tubeWaveAdBlockEnabled && isDirectAdNetworkUrl(urlStr)) {
            var isJsonNoop = urlStr.indexOf('/youtubei/v1/player/ad_break') !== -1 ||
              urlStr.indexOf('/get_midroll_') !== -1;
            return Promise.resolve(new Response(isJsonNoop ? '{}' : '', {
              status: 200,
              statusText: 'OK',
              headers: { 'content-type': isJsonNoop ? 'application/json' : 'text/plain' }
            }));
          }
          var isYtApi = isYouTubeAdApiUrl(urlStr);
          var isGetWatch = urlStr.indexOf('/youtubei/v1/get_watch') !== -1;
          return origFetch.apply(this, arguments).then(function(response) {
            if (!isYtApi) return response;
            var ct = '';
            try { ct = (response.headers.get('content-type') || '').toLowerCase(); } catch (e) {}
            if (ct.indexOf('application/json') === -1) return response;
            return response.clone().text().then(function(bodyText) {
              try {
                var parsed = JSON.parse(bodyText);
                checkPlayabilityForBotWall(parsed);
                if (window.__tubeWaveAdBlockEnabled) {
                  if (isGetWatch) {
                    stripPlayerAdFieldsFast(parsed, 0);
                  } else {
                    stripYouTubeAds(parsed, 0);
                  }
                }
                var headers = new Headers(response.headers);
                headers.delete('content-length');
                return new Response(JSON.stringify(parsed), {
                  status: response.status,
                  statusText: response.statusText,
                  headers: headers
                });
              } catch (e) {
                return response;
              }
            }).catch(function() {
              return response;
            });
          });
        };
      }

      if (window.XMLHttpRequest) {
        var origOpen = XMLHttpRequest.prototype.open;
        var origSend = XMLHttpRequest.prototype.send;
        XMLHttpRequest.prototype.open = function(method, url) {
          this.__tubeWaveUrl = typeof url === 'string' ? url : '';
          this.__tubeWaveBlockedAdXhr = !!(window.__tubeWaveAdBlockEnabled && isDirectAdNetworkUrl(this.__tubeWaveUrl));
          if (!this.__tubeWaveBlockedAdXhr && !this.__tubeWaveHooked && isYouTubeAdApiUrl(this.__tubeWaveUrl)) {
            this.__tubeWaveHooked = true;
            var isGetWatchXhr = this.__tubeWaveUrl.indexOf('/youtubei/v1/get_watch') !== -1;
            var xhr = this;
            xhr.addEventListener('readystatechange', function() {
              if (xhr.readyState === 4 && xhr.status === 200) {
                var rt = '';
                try { rt = xhr.responseType || ''; } catch (e) {}
                if (rt && rt !== 'text') return;
                try {
                  if (typeof xhr.responseText !== 'string') return;
                  var parsed = JSON.parse(xhr.responseText);
                  checkPlayabilityForBotWall(parsed);
                  if (window.__tubeWaveAdBlockEnabled) {
                    if (isGetWatchXhr) {
                      stripPlayerAdFieldsFast(parsed, 0);
                    } else {
                      stripYouTubeAds(parsed, 0);
                    }
                    var cleaned = JSON.stringify(parsed);
                    Object.defineProperty(xhr, 'responseText', { configurable: true, get: function() { return cleaned; } });
                    Object.defineProperty(xhr, 'response', { configurable: true, get: function() { return cleaned; } });
                  }
                } catch (e) {}
              }
            });
          }
          return origOpen.apply(this, arguments);
        };
        XMLHttpRequest.prototype.send = function() {
          if (this.__tubeWaveBlockedAdXhr) {
            var self = this;
            var emptyPayload = (self.__tubeWaveUrl.indexOf('/youtubei/v1/player/ad_break') !== -1 ||
              self.__tubeWaveUrl.indexOf('/get_midroll_') !== -1) ? '{}' : '';
            setTimeout(function() {
              try {
                Object.defineProperty(self, 'readyState', { configurable: true, get: function() { return 4; } });
                Object.defineProperty(self, 'status', { configurable: true, get: function() { return 200; } });
                Object.defineProperty(self, 'responseText', { configurable: true, get: function() { return emptyPayload; } });
                Object.defineProperty(self, 'response', { configurable: true, get: function() { return emptyPayload; } });
                self.dispatchEvent(new Event('readystatechange'));
                self.dispatchEvent(new Event('load'));
                self.dispatchEvent(new Event('loadend'));
              } catch (e) {}
            }, 0);
            return;
          }
          return origSend.apply(this, arguments);
        };
      }

      // 4. CSS Hiding for YouTube Banners, Promoted Cards, and Enforcement/Nudge Popups
      window.__tubeWaveApplyAdBlockStyle = function() {
        var existing = document.getElementById('tubewave-adblock-style');
        if (!window.__tubeWaveAdBlockEnabled) {
          if (existing) existing.remove();
          return;
        }
        if (existing) return;
        var parent = document.head || document.documentElement;
        if (!parent) return;
        var style = document.createElement('style');
        style.id = 'tubewave-adblock-style';
        style.textContent = [
          'ytm-promoted-sparkles-web-renderer,',
          'ytm-promoted-sparkles-text-search-renderer,',
          'ytm-promoted-video-renderer,',
          'ytm-companion-slot-renderer,',
          'ytm-ad-slot-renderer,',
          'ytm-in-feed-ad-layout-renderer,',
          'ytd-ad-slot-renderer,',
          'ad-slot-renderer,',
          'ytd-in-feed-ad-layout-renderer,',
          'ytd-promoted-sparkles-web-renderer,',
          'ytd-display-ad-renderer,',
          'ytd-action-companion-ad-renderer,',
          'ytd-companion-slot-renderer,',
          'ytd-banner-promo-renderer,',
          'ytd-statement-banner-renderer,',
          'ytd-enforcement-message-view-model,',
          'ytm-mealbar-promo-renderer,',
          'ytmusic-mealbar-promo-renderer,',
          '#masthead-ad,',
          '#player-ads,',
          '.ytp-ad-module,',
          '.ytp-ad-overlay-container,',
          '.ytp-ad-text-overlay,',
          '.ytp-ad-player-overlay,',
          '.ytp-ad-player-overlay-instream-info,',
          '.ytp-ad-survey-player-overlay,',
          '.ytp-ad-player-overlay-layout {',
          '  display: none !important;',
          '  visibility: hidden !important;',
          '  height: 0 !important;',
          '}'
        ].join('\n');
        parent.appendChild(style);
      };
      window.__tubeWaveApplyAdBlockStyle();

      function extractVideoId(urlStr) {
        try {
          var u = new URL(urlStr);
          if (u.searchParams && u.searchParams.get('v')) {
            return u.searchParams.get('v');
          }
          var shortsMatch = u.pathname.match(/\/shorts\/([a-zA-Z0-9_-]{6,})/);
          if (shortsMatch) return shortsMatch[1];
          var liveMatch = u.pathname.match(/\/live\/([a-zA-Z0-9_-]{6,})/);
          if (liveMatch) return liveMatch[1];
        } catch (e) {}
        return '';
      }

      function reportBotWallOnce() {
        if (!isTopFrame) return;
        var vid = extractVideoId(location.href);
        if (!vid || !window.AndroidMediaBridge || !window.AndroidMediaBridge.onBotCheckDetected) return;
        var key = vid + '@' + location.pathname;
        if (window.__tubeWaveLastBotReportKey === key) return;
        window.__tubeWaveLastBotReportKey = key;
        window.AndroidMediaBridge.onBotCheckDetected(vid);
      }

      function isAdCurrentlyPlaying() {
        var player = document.getElementById('movie_player') || document.querySelector('.html5-video-player');
        if (player) {
          if (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting')) {
            return true;
          }
          try {
            if (typeof player.getAdState === 'function' && player.getAdState() === 1) {
              return true;
            }
          } catch (e) {}
        }
        if ((location.pathname || '').indexOf('/shorts') === 0) {
          var activeShort = document.querySelector('ytm-reel-video-renderer[is-active], ytd-reel-video-renderer[is-active]');
          if (activeShort && activeShort.querySelector('ytm-ad-slot-renderer, ytd-ad-slot-renderer, ad-badge-view-model, [is-ad]')) {
            return true;
          }
        }
        return !!document.querySelector(
          '#movie_player .ytp-ad-skip-button, #movie_player .ytp-skip-ad-button, #movie_player .ytp-ad-skip-button-modern, #movie_player .ytp-ad-simple-ad-badge, #movie_player .ytp-ad-duration-remaining, .html5-video-player .ytp-ad-simple-ad-badge, .html5-video-player .ytp-ad-duration-remaining'
        );
      }

      function isPlayerActivelyPlaying(media) {
        try {
          var player = document.getElementById('movie_player');
          if (player && typeof player.getPlayerState === 'function') {
            var st = player.getPlayerState();
            if (st === 1) return true;
          }
        } catch (e) {}
        return !!(media && !media.paused && !media.ended && media.readyState >= 2);
      }

      function resumePlaybackSafe(media) {
        if (window.__tubeWaveNativePaused || window.__tubeWaveUserPaused || isAdCurrentlyPlaying()) return;
        var activeMedia = media || findActiveMedia();
        if (isPlayerActivelyPlaying(activeMedia)) return;

        var clickedPlayBtn = false;
        try {
          var player = document.getElementById('movie_player');
          if (player && typeof player.playVideo === 'function') {
            player.playVideo();
          }
        } catch (e) {}

        if (activeMedia && activeMedia.paused && !activeMedia.ended) {
          activeMedia.play().catch(function() {
            clickFallbackPlayButton();
          });
        } else {
          clickFallbackPlayButton();
        }

        function clickFallbackPlayButton() {
          if (clickedPlayBtn || isAdCurrentlyPlaying()) return;
          if (window.__tubeWaveNativePaused || window.__tubeWaveUserPaused) return;
          var cur = findActiveMedia();
          if (isPlayerActivelyPlaying(cur)) return;
          var selectors = [
            '.ytp-large-play-button',
            '.ytp-play-button',
            '.player-controls-middle button[aria-label*="Play"]',
            'button[aria-label="Play"]',
            'button[aria-label*="Play video"]'
          ];
          for (var s = 0; s < selectors.length; s++) {
            var btns = document.querySelectorAll(selectors[s]);
            for (var i = 0; i < btns.length; i++) {
              var b = btns[i];
              if (b.offsetParent === null && s > 0) continue;
              clickedPlayBtn = true;
              window.__tubeWaveSyntheticActionAt = Date.now();
              try { b.click(); } catch (e) {}
              return;
            }
          }
        }
      }

      function ensurePlayingAfterAd() {
        var delays = [0, 120, 280, 520, 900, 1400, 2100, 3000, 4200];
        delays.forEach(function(delay) {
          setTimeout(function() {
            if (window.__tubeWaveNativePaused || window.__tubeWaveUserPaused || isAdCurrentlyPlaying()) return;
            var media = findActiveMedia();
            if (!isPlayerActivelyPlaying(media)) {
              resumePlaybackSafe(media);
            }
          }, delay);
        });
      }

      function getVideoCenterFractions() {
        var cx = 0.5;
        var cy = 0.25;
        try {
          var vw = window.innerWidth || document.documentElement.clientWidth || 0;
          var vh = window.innerHeight || document.documentElement.clientHeight || 0;
          var target = document.getElementById('movie_player') ||
            document.querySelector('.html5-video-player') ||
            document.querySelector('video');
          if (target && vw > 0 && vh > 0) {
            var r = target.getBoundingClientRect();
            if (r && r.width > 40 && r.height > 40) {
              cx = Math.max(0.15, Math.min(0.85, (r.left + r.width / 2) / vw));
              cy = Math.max(0.10, Math.min(0.90, (r.top + r.height / 2) / vh));
              return { x: cx, y: cy };
            }
          }
          if ((location.hostname || '').indexOf('music.youtube.com') !== -1) {
            cy = 0.5;
          }
        } catch (e) {}
        return { x: cx, y: cy };
      }

      function notifyAdBlockStatus(msg) {
        if (!isTopFrame) return;
        try {
          if (window.AndroidMediaBridge && window.AndroidMediaBridge.onAdBlockStatus) {
            var center = getVideoCenterFractions();
            window.AndroidMediaBridge.onAdBlockStatus(msg || '', center.x, center.y);
          }
        } catch (e) {}
      }

      function handleActiveAdsAndPrompts() {
        if (!window.__tubeWaveAdBlockEnabled) return;
        window.__tubeWaveApplyAdBlockStyle();

        // Skip any active video ad cleanly without stalling MSE buffering
        var isAdPlaying = isAdCurrentlyPlaying();
        var video = document.querySelector('video');
        if (isAdPlaying) {
          var now = Date.now();
          if (window.__tubeWaveAdActiveSince === 0) {
            window.__tubeWaveAdActiveSince = now;
          }
          window.__tubeWaveWasAdPlaying = true;
          window.__tubeWaveAdEndedAt = now;
          window.__tubeWaveUserPaused = false;
          window.__tubeWaveNativePaused = false;
          if (video) {
            if (window.__tubeWaveSavedMuted === null) {
              window.__tubeWaveSavedMuted = video.muted;
            }
            video.muted = true;
            if (
              video.readyState >= 1 &&
              isFinite(video.duration) &&
              video.duration > 0.2 &&
              video.currentTime < video.duration - 0.12 &&
              now - window.__tubeWaveLastAdSeekAt >= 250
            ) {
              window.__tubeWaveLastAdSeekAt = now;
              try {
                var p = document.getElementById('movie_player');
                if (p && typeof p.seekTo === 'function') {
                  p.seekTo(video.duration, true);
                }
              } catch (e) {}
              try { video.currentTime = Math.max(0, video.duration - 0.05); } catch (e) {}
            }
          }
          var skipButtons = document.querySelectorAll('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern, .ytp-ad-skip-button-slot button, button[class*="skip"]');
          for (var i = 0; i < skipButtons.length; i++) {
            window.__tubeWaveSyntheticActionAt = now;
            try { skipButtons[i].click(); } catch (e) {}
          }
          if (!window.__tubeWaveAdNoticeShown) {
            window.__tubeWaveAdNoticeShown = true;
            notifyAdBlockStatus('Blocking advertisement...');
          }
        } else {
          window.__tubeWaveAdActiveSince = 0;
          if (video && window.__tubeWaveSavedMuted !== null) {
            video.muted = window.__tubeWaveSavedMuted;
            window.__tubeWaveSavedMuted = null;
          }
          if (window.__tubeWaveAdNoticeShown) {
            window.__tubeWaveAdNoticeShown = false;
            notifyAdBlockStatus('Advertisement blocked');
          }
          if (window.__tubeWaveWasAdPlaying) {
            window.__tubeWaveWasAdPlaying = false;
            window.__tubeWaveAdEndedAt = Date.now();
            window.__tubeWaveUserPaused = false;
            window.__tubeWaveNativePaused = false;
            ensurePlayingAfterAd();
          } else if (
            Date.now() - window.__tubeWaveAdEndedAt <= 5500 &&
            !window.__tubeWaveUserPaused &&
            !window.__tubeWaveNativePaused &&
            !isYouTubeFeedPreviewPage() &&
            !isPlayerActivelyPlaying(video)
          ) {
            resumePlaybackSafe(video);
          }
        }

        // Dismiss soft "Sign in" or promo popups without breaking login page
        if (location.hostname.indexOf('youtube.com') !== -1) {
          var dismissBtns = document.querySelectorAll('ytm-mealbar-promo-renderer button, tp-yt-paper-dialog ytd-button-renderer button');
          for (var d = 0; d < dismissBtns.length; d++) {
            var txt = (dismissBtns[d].textContent || '').trim().toLowerCase();
            if (txt === 'no thanks' || txt === 'dismiss' || txt === 'not now' || txt === 'skip trial') {
              window.__tubeWaveSyntheticActionAt = Date.now();
              try { dismissBtns[d].click(); } catch (e) {}
            }
          }
        }

        // Detect hard "Sign in to confirm you're not a bot" player block
        var errContainer = document.querySelector('#player-error-message-renderer, ytm-playability-error-supported-renderers, yt-playability-error-supported-renderers, .ytp-error-content-wrap-reason');
        if (errContainer && /confirm you.?re not a bot|not a bot/i.test(errContainer.textContent || '')) {
          reportBotWallOnce();
        }
      }

      function seedPreferredQualityStorage() {
        try {
          var host = (location.hostname || '').toLowerCase();
          if (host.indexOf('youtube.com') === -1 || host.indexOf('music.youtube.com') !== -1) return;
          var now = Date.now();
          var payload = JSON.stringify({
            data: JSON.stringify({ quality: 1080, previousQuality: 1080 }),
            expiration: now + 30 * 24 * 60 * 60 * 1000,
            creation: now
          });
          if (window.localStorage) {
            window.localStorage.setItem('yt-player-quality', payload);
          }
        } catch (e) {}
      }
      seedPreferredQualityStorage();

      function applyPreferredVideoQuality() {
        if (!isTopFrame) return;
        try {
          var host = (location.hostname || '').toLowerCase();
          if (host.indexOf('youtube.com') === -1 || host.indexOf('music.youtube.com') !== -1) return;
          if (isYouTubeFeedPreviewPage() || isAdCurrentlyPlaying()) return;
          var vid = extractVideoId(location.href) || location.pathname;
          if (!vid) return;
          if (window.__tubeWaveManualQualityKey === vid) return;
          if (window.__tubeWaveQualityDoneKey && window.__tubeWaveQualityDoneKey !== vid) {
            window.__tubeWaveQualityDoneKey = '';
          }
          var player = document.getElementById('movie_player') || document.querySelector('.html5-video-player');
          if (!player) return;
          var levels = (typeof player.getAvailableQualityLevels === 'function')
            ? (player.getAvailableQualityLevels() || [])
            : [];
          if (!levels || levels.length === 0) return;

          var preferredOrder = ['hd1080', 'hd720', 'large'];
          var targetQuality = '';
          for (var i = 0; i < preferredOrder.length; i++) {
            if (levels.indexOf(preferredOrder[i]) !== -1) {
              targetQuality = preferredOrder[i];
              break;
            }
          }
          if (!targetQuality) {
            for (var j = 0; j < levels.length; j++) {
              if (levels[j] && levels[j] !== 'auto' && levels[j] !== 'unknown') {
                targetQuality = levels[j];
                break;
              }
            }
          }
          if (!targetQuality) return;

          var currentQuality = (typeof player.getPlaybackQuality === 'function')
            ? player.getPlaybackQuality()
            : '';
          if (currentQuality === targetQuality) {
            window.__tubeWaveQualityDoneKey = vid;
            return;
          }

          var now = Date.now();
          if (window.__tubeWaveQualityTargetKey === vid && now - window.__tubeWaveLastQualitySetAt < 1200) return;
          window.__tubeWaveQualityTargetKey = vid;
          window.__tubeWaveLastQualitySetAt = now;
          seedPreferredQualityStorage();
          if (typeof player.setPlaybackQualityRange === 'function') {
            player.setPlaybackQualityRange(targetQuality, targetQuality);
          }
          if (typeof player.setPlaybackQuality === 'function') {
            player.setPlaybackQuality(targetQuality);
          }
        } catch (e) {}
      }

      function getMetadata() {
        var ms = navigator.mediaSession && navigator.mediaSession.metadata;
        var title = (ms && ms.title) ? ms.title : '';
        if (!title) {
          var titleSelectors = [
            'ytmusic-player-bar .title',
            'h2.slim-video-information-title span',
            'h2.slim-video-information-title',
            'ytm-slim-video-metadata-section-renderer h2',
            '.ytm-video-meta-block h2',
            'h1.ytd-watch-metadata yt-formatted-string',
            '#title h1 yt-formatted-string',
            'ytm-shorts-lockup-view-model h3'
          ];
          for (var i = 0; i < titleSelectors.length; i++) {
            var el = document.querySelector(titleSelectors[i]);
            if (el && el.textContent && el.textContent.trim().length > 0) {
              title = el.textContent.trim();
              break;
            }
          }
        }
        if (!title) {
          title = (document.title || 'YouTube Premium').replace(/\s*-\s*YouTube.*$/i, '').trim();
        }
        if (!title) title = 'YouTube Premium';

        var artist = (ms && ms.artist) ? ms.artist : '';
        if (!artist) {
          var artistSelectors = [
            'ytmusic-player-bar .byline',
            '.slim-owner-icon-and-title .ytm-badge-and-byline-item-byline',
            '.slim-owner-channel-name',
            'ytm-slim-owner-renderer .yt-core-attributed-string',
            '#owner #channel-name a',
            'ytd-channel-name a'
          ];
          for (var j = 0; j < artistSelectors.length; j++) {
            var aEl = document.querySelector(artistSelectors[j]);
            if (aEl && aEl.textContent && aEl.textContent.trim().length > 0) {
              artist = aEl.textContent.trim();
              break;
            }
          }
        }
        if (!artist) artist = 'YouTube';

        var artwork = '';
        if (ms && ms.artwork && ms.artwork.length > 0) {
          artwork = ms.artwork[ms.artwork.length - 1].src || '';
        }
        if (!artwork) {
          var vid = extractVideoId(location.href);
          if (vid) {
            artwork = 'https://i.ytimg.com/vi/' + vid + '/hqdefault.jpg';
          } else {
            var ogImg = document.querySelector('meta[property="og:image"]');
            if (ogImg && ogImg.content) artwork = ogImg.content;
          }
        }
        return { title: title, artist: artist, artwork: artwork };
      }

      function isYouTubeFeedPreviewPage() {
        if (location.hostname.indexOf('youtube.com') === -1) return false;
        if (location.hostname.indexOf('music.youtube.com') !== -1) return false;
        var p = location.pathname || '/';
        return p === '/' || p.indexOf('/results') === 0 || p.indexOf('/feed') === 0 || p.indexOf('/@') === 0 || p.indexOf('/channel') === 0;
      }

      function findActiveMedia() {
        var videos = document.querySelectorAll('video, audio');
        var best = null;
        var feedPreviewOnly = isYouTubeFeedPreviewPage();
        for (var i = 0; i < videos.length; i++) {
          var v = videos[i];
          if (feedPreviewOnly && v.muted) continue;
          if (!v.paused && !v.ended) return v;
          if (!best && (v.currentSrc || v.src || v.readyState > 0)) {
            best = v;
          }
        }
        if (feedPreviewOnly && best && best.muted) return null;
        return best;
      }

      function reportMediaState() {
        if (!isTopFrame || !window.AndroidMediaBridge) return;
        var media = findActiveMedia();
        var meta = getMetadata();
        var hasMedia = !!media;
        var isPlaying = !!(media && !media.paused && !media.ended);
        var posMs = media && isFinite(media.currentTime) ? Math.floor(media.currentTime * 1000) : 0;
        var durMs = media && isFinite(media.duration) ? Math.floor(media.duration * 1000) : 0;
        window.AndroidMediaBridge.onMediaStateChanged(
          isPlaying,
          hasMedia,
          meta.title,
          meta.artist,
          meta.artwork,
          posMs,
          durMs,
          location.href
        );
      }

      function attachMediaListeners(media) {
        if (!isTopFrame || !media || media === window.__tubeWaveObservedVideo) return;
        window.__tubeWaveObservedVideo = media;
        var events = ['play', 'playing', 'pause', 'ended', 'loadedmetadata', 'loadeddata', 'canplay', 'durationchange', 'emptied'];
        events.forEach(function(evt) {
          media.addEventListener(evt, function() {
            if (evt === 'loadedmetadata' || evt === 'loadeddata' || evt === 'canplay' || evt === 'play' || evt === 'playing' || evt === 'durationchange') {
              handleActiveAdsAndPrompts();
              applyPreferredVideoQuality();
            }
            var justFinishedAd = window.__tubeWaveWasAdPlaying || (Date.now() - window.__tubeWaveAdEndedAt <= 5500);
            if (evt === 'pause' && !media.ended && media.readyState >= 1) {
              var sincePlayerTap = Date.now() - window.__tubeWaveLastPlayerPauseTapAt;
              if (!isAdCurrentlyPlaying() && Date.now() - window.__tubeWaveAdEndedAt > 600 && sincePlayerTap <= 900) {
                window.__tubeWaveUserPaused = true;
              } else if (!window.__tubeWaveNativePaused && !window.__tubeWaveUserPaused) {
                setTimeout(function() {
                  resumePlaybackSafe(media);
                }, 75);
                setTimeout(function() {
                  resumePlaybackSafe(media);
                }, 280);
              }
            }
            if ((evt === 'loadedmetadata' || evt === 'loadeddata' || evt === 'canplay') && justFinishedAd) {
              if (!window.__tubeWaveNativePaused && !window.__tubeWaveUserPaused && !isAdCurrentlyPlaying() && media.paused && !media.ended) {
                resumePlaybackSafe(media);
              }
            }
            if (evt === 'ended' && justFinishedAd) {
              window.__tubeWaveAdEndedAt = Date.now();
              window.__tubeWaveUserPaused = false;
              window.__tubeWaveNativePaused = false;
              ensurePlayingAfterAd();
            }
            if (evt === 'play' || evt === 'playing') {
              window.__tubeWaveNativePaused = false;
              window.__tubeWaveUserPaused = false;
            }
            reportMediaState();
          }, false);
        });
        reportMediaState();
      }

      function scanMedia() {
        handleActiveAdsAndPrompts();
        applyPreferredVideoQuality();
        if (window.__tubeWaveApplyResponsiveStyle) window.__tubeWaveApplyResponsiveStyle();
        if (!isTopFrame) return;
        var media = findActiveMedia();
        if (media && media !== window.__tubeWaveObservedVideo) {
          attachMediaListeners(media);
        } else {
          reportMediaState();
        }
      }

      var observer = new MutationObserver(function() {
        handleActiveAdsAndPrompts();
        if (!isTopFrame) return;
        var media = findActiveMedia();
        if (media && media !== window.__tubeWaveObservedVideo) {
          attachMediaListeners(media);
        }
      });
      if (document.documentElement) {
        window.__tubeWaveApplyResponsiveStyle();
        observer.observe(document.documentElement, { childList: true, subtree: true });
      } else {
        document.addEventListener('DOMContentLoaded', function() {
          window.__tubeWaveApplyAdBlockStyle();
          window.__tubeWaveApplyResponsiveStyle();
          if (document.documentElement) {
            observer.observe(document.documentElement, { childList: true, subtree: true });
          }
        }, { once: true });
      }
      if (isTopFrame) {
        setInterval(scanMedia, 400);
      }

      window.__tubeWaveSetAdBlockEnabled = function(enabled) {
        window.__tubeWaveAdBlockEnabled = !!enabled;
        window.__tubeWaveApplyAdBlockStyle();
      };

      window.__tubeWavePlay = function() {
        window.__tubeWaveNativePaused = false;
        window.__tubeWaveUserPaused = false;
        window.__tubeWaveUserGestureAt = Date.now();
        var media = findActiveMedia();
        if (media) {
          media.play().catch(function() {
            var btn = document.querySelector('#play-pause-button, ytmusic-player-bar #play-pause-button, .ytp-play-button, button[aria-label="Play"], .player-controls-middle button');
            if (btn) btn.click();
          });
        } else {
          var playBtn = document.querySelector('#play-pause-button, ytmusic-player-bar #play-pause-button, .ytp-play-button, button[aria-label*="Play"]');
          if (playBtn) playBtn.click();
        }
        setTimeout(reportMediaState, 150);
      };

      window.__tubeWavePause = function() {
        window.__tubeWaveNativePaused = true;
        window.__tubeWaveUserPaused = true;
        window.__tubeWaveUserGestureAt = Date.now();
        var videos = document.querySelectorAll('video, audio');
        for (var i = 0; i < videos.length; i++) {
          if (!videos[i].paused) videos[i].pause();
        }
        setTimeout(reportMediaState, 150);
      };

      window.__tubeWaveTogglePlayPause = function() {
        var media = findActiveMedia();
        if (media && !media.paused && !media.ended) {
          window.__tubeWavePause();
        } else {
          window.__tubeWavePlay();
        }
      };

      window.__tubeWaveNext = function() {
        window.__tubeWaveUserGestureAt = Date.now();
        window.__tubeWaveNativePaused = false;
        var nextSelectors = [
          'ytmusic-player-bar .next-button',
          'tp-yt-paper-icon-button.next-button',
          '.next-button',
          'a.ytp-next-button:not([aria-disabled="true"])',
          'button.ytp-next-button:not([aria-disabled="true"])',
          'button[aria-label="Next video"]:not([disabled])',
          'button[aria-label="Next"]:not([disabled])',
          'ytm-custom-control button[aria-label*="Next"]:not([disabled])',
          '.player-controls-middle button[aria-label*="Next"]:not([disabled])'
        ];
        for (var i = 0; i < nextSelectors.length; i++) {
          var btn = document.querySelector(nextSelectors[i]);
          if (btn) {
            btn.click();
            setTimeout(reportMediaState, 400);
            return 'clicked';
          }
        }
        var player = document.getElementById('movie_player');
        if (player && typeof player.nextVideo === 'function') {
          try {
            player.nextVideo();
            setTimeout(reportMediaState, 400);
            return 'player_api';
          } catch (e) {}
        }
        var currentVid = extractVideoId(location.href);
        var links = document.querySelectorAll('ytm-compact-video-renderer a[href*="/watch?v="], ytd-compact-video-renderer a[href*="/watch?v="], a.compact-media-item-image[href*="/watch?v="], a[href^="/watch?v="]');
        for (var j = 0; j < links.length; j++) {
          var href = links[j].getAttribute('href') || '';
          var candidateId = extractVideoId(new URL(href, location.origin).href);
          if (candidateId && candidateId !== currentVid) {
            links[j].click();
            setTimeout(reportMediaState, 500);
            return 'up_next_link';
          }
        }
        return 'none';
      };

      window.__tubeWavePrevious = function() {
        window.__tubeWaveUserGestureAt = Date.now();
        window.__tubeWaveNativePaused = false;
        var prevSelectors = [
          'ytmusic-player-bar .previous-button',
          'tp-yt-paper-icon-button.previous-button',
          '.previous-button',
          'a.ytp-prev-button:not([aria-disabled="true"])',
          'button.ytp-prev-button:not([aria-disabled="true"])',
          'button[aria-label="Previous video"]:not([disabled])',
          'button[aria-label="Previous"]:not([disabled])',
          'ytm-custom-control button[aria-label*="Previous"]:not([disabled])',
          '.player-controls-middle button[aria-label*="Previous"]:not([disabled])'
        ];
        for (var i = 0; i < prevSelectors.length; i++) {
          var btn = document.querySelector(prevSelectors[i]);
          if (btn) {
            btn.click();
            setTimeout(reportMediaState, 400);
            return 'clicked';
          }
        }
        var player = document.getElementById('movie_player');
        if (player && typeof player.previousVideo === 'function') {
          try {
            player.previousVideo();
            setTimeout(reportMediaState, 400);
            return 'player_api';
          } catch (e) {}
        }
        return 'fallback_back';
      };

      window.__tubeWaveSeekTo = function(ms) {
        var media = findActiveMedia();
        if (media && isFinite(ms)) {
          media.currentTime = Math.max(0, ms / 1000.0);
          reportMediaState();
        }
      };

      scanMedia();
    })();
    """.trimIndent()
}
