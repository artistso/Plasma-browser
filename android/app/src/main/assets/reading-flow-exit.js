/*
 * Plasma IV Readable Flow cleanup. MIT; see repository LICENSE.
 * Only remove native-generated identifiers for this document.
 */
(function(token) {
  'use strict';
  if (!/^[a-f0-9]{32}$/.test(token)) return 'blocked';
  var styleId = 'plasma-reading-style-' + token;
  var marker = 'data-plasma-reading-' + token;
  var style = document.getElementById(styleId);
  if (style && style.tagName === 'STYLE' &&
      style.getAttribute('data-plasma-reading-owner') === token && style.parentNode) {
    style.parentNode.removeChild(style);
  }
  var nodes = document.querySelectorAll('[' + marker + '="1"]');
  for (var i = 0; i < nodes.length; i++) nodes[i].removeAttribute(marker);
  return 'reverted';
})
