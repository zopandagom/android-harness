package __PACKAGE__

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Hilt 그래프의 루트. 앱 전체에서 한 번만 만드는 객체(Repository 구현 등)를 여기서부터 주입한다. */
@HiltAndroidApp
class __APP_NAME__Application : Application()
