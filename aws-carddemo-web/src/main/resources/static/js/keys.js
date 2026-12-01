// Function keys. F1 to F24 pressed alone belong to the application, as in a terminal emulator:
// the key presses the button the screen has for it, which posts the screen's form the normal
// way, and the whole page loads again. Where there is no such button (a page that is not a
// screen), and for a function key pressed together with Ctrl, Alt, Meta or Shift, and for every
// other key, nothing is done here and the key is the browser's. This script makes no request.
(function () {
  'use strict';

  document.addEventListener('keydown', function (event) {
    if (event.ctrlKey || event.altKey || event.metaKey || event.shiftKey || event.repeat) {
      return;
    }
    if (!/^F([1-9]|1[0-9]|2[0-4])$/.test(event.key)) {
      return;
    }
    var button = document.querySelector('form[data-screen] button[data-key="' + event.key + '"]');
    if (!button) {
      return;
    }
    event.preventDefault();
    button.click();
  });

  // A field whose content is hidden holds a mark in place of it, one character longer than the
  // field takes, so that nothing can be typed while the mark stands. On a terminal what is typed
  // replaces what the field holds; here the mark is selected when the field gets the cursor, on
  // the page as it opens too, so that the first character typed replaces it.
  function selectMark(field) {
    if (field && field.type === 'password' && field.maxLength > 0 && field.value.length > field.maxLength) {
      field.select();
    }
  }

  document.addEventListener('focusin', function (event) {
    selectMark(event.target);
  });
  document.addEventListener('click', function (event) {
    selectMark(event.target);
  });
  window.addEventListener('pageshow', function () {
    selectMark(document.activeElement);
  });
}());
