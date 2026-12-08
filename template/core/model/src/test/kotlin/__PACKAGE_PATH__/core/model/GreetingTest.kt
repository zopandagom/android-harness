package __PACKAGE__.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun `처음에는 환영 문구를 보여 준다`() {
        assertEquals("앱 에 오신 것을 환영합니다", Greeting(name = "앱").message)
    }

    @Test
    fun `인사하면 횟수가 1 늘어난 새 값을 돌려준다`() {
        val greeting = Greeting(name = "앱").waved()

        assertEquals(1, greeting.waveCount)
        assertEquals("앱 에서 1번 인사했습니다", greeting.message)
    }
}
