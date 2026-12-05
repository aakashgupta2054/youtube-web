package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.WebView

@SuppressLint("ViewConstructor")
class BackgroundWebView(context: Context) : WebView(context) {

  @Volatile var isDestroyed: Boolean = false

  override fun onWindowVisibilityChanged(visibility: Int) {
    if (isAttachedToWindow && visibility != View.VISIBLE) {
      super.onWindowVisibilityChanged(View.VISIBLE)
    } else {
      super.onWindowVisibilityChanged(visibility)
    }
  }

  override fun onVisibilityChanged(changedView: View, visibility: Int) {
    if (isAttachedToWindow && visibility != View.VISIBLE) {
      super.onVisibilityChanged(changedView, View.VISIBLE)
    } else {
      super.onVisibilityChanged(changedView, visibility)
    }
  }

  override fun destroy() {
    isDestroyed = true
    super.destroy()
  }
}
