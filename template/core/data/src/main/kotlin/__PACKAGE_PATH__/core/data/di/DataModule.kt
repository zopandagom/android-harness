package __PACKAGE__.core.data.di

import __PACKAGE__.core.data.GreetingRepository
import __PACKAGE__.core.data.InMemoryGreetingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds
    abstract fun bindsGreetingRepository(repository: InMemoryGreetingRepository): GreetingRepository
}
