package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
class IosPlatformFileGateway : PlatformFileGateway {

    override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean {
        val path = NSTemporaryDirectory() + nomeFilePredefinito
        val nsStr = json as NSString
        nsStr.writeToFile(path, true, NSUTF8StringEncoding, null)
        val fileUrl = NSURL.fileURLWithPath(path)
        return presentaCondivisione(fileUrl)
    }

    override suspend fun importaBackup(): String? {
        return null
    }

    override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean {
        val json = CondivisioneOrario.serializza(orario)
        val path = NSTemporaryDirectory() + nomeFile
        val nsStr = json as NSString
        nsStr.writeToFile(path, true, NSUTF8StringEncoding, null)
        val fileUrl = NSURL.fileURLWithPath(path)
        return presentaCondivisione(fileUrl)
    }

    override suspend fun leggiTestoDaUri(uriString: String): String? {
        val url = NSURL.URLWithString(uriString) ?: return null
        val securityScoped = url.startAccessingSecurityScopedResource()
        try {
            return NSString.stringWithContentsOfURL(url, NSUTF8StringEncoding, null)
        } finally {
            if (securityScoped) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }

    private suspend fun presentaCondivisione(fileUrl: NSURL): Boolean = withContext(Dispatchers.Main) {
        val app = UIApplication.sharedApplication
        val window = app.keyWindow ?: (app.windows.firstOrNull() as? UIWindow)
        val topVc = findTopViewController(window?.rootViewController) ?: return@withContext false

        val activityVc = UIActivityViewController(listOf(fileUrl), null)
        activityVc.popoverPresentationController?.apply {
            sourceView = topVc.view
            sourceRect = topVc.view.bounds
        }
        topVc.presentViewController(activityVc, animated = true, completion = null)
        true
    }

    private fun findTopViewController(root: UIViewController?): UIViewController? {
        var current = root
        while (current?.presentedViewController != null) {
            current = current.presentedViewController
        }
        return current
    }
}

