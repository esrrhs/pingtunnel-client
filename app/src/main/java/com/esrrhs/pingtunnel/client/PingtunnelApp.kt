package com.esrrhs.pingtunnel.client

import android.app.Application
import android.content.Context
import com.esrrhs.pingtunnel.client.util.DirectProxySelector
import com.esrrhs.pingtunnel.client.util.LanguagePackManager

/**
 * 进程入口。
 */
class PingtunnelApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LanguagePackManager.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        DirectProxySelector.install()
    }
}
