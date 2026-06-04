package com.example.qall.di


import android.content.Context
import com.example.qall.data.api.FirebaseAuthService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.StreamVideoBuilder
import io.getstream.video.android.model.User
import javax.inject.Singleton





@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseAuthService(auth: FirebaseAuth): FirebaseAuthService =
        FirebaseAuthService(auth)

    @Provides
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    fun provideStreamVideo(@ApplicationContext context: Context, auth: FirebaseAuth): StreamVideo {
        StreamVideo.removeClient() // OPTIONAL: only if app restarts, usually not needed unless manually creating multiple

        val existing = StreamVideo.instanceOrNull()
        if (existing != null) return existing

        val user = auth.currentUser!!
        return StreamVideoBuilder(
            context = context,
            apiKey = "y6c7wq9mvyfr",
            user = User(id = user.uid, name = user.displayName ?: user.uid),
            token = StreamVideo.devToken(user.uid)
        ).build()
    }
}
