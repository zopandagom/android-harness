package __PACKAGE__.core.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class InMemoryGreetingRepositoryTest {
    @Test
    fun `인사하면 저장된 인사 횟수가 늘어난다`() = runTest {
        val repository = InMemoryGreetingRepository()

        repository.wave()

        assertEquals(1, repository.greeting.first().waveCount)
    }
}
