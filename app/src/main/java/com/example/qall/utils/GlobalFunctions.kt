package com.example.qall.utils

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import androidx.core.animation.doOnEnd
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.bumptech.glide.Glide
import com.example.qall.R
import com.example.qall.databinding.LoadingViewBinding

object GlobalFunctions {

    private lateinit var scaleAnimator: AnimatorSet
    private var loadingDialog: Dialog? = null
    fun FragmentManager.replaceFragmentWithAnimation(
        containerId: Int,
        fragment: Fragment,
        enterAnim: Int = android.R.anim.slide_in_left,
        exitAnim: Int = android.R.anim.slide_out_right,
        popEnterAnim: Int = android.R.anim.slide_in_left,
        popExitAnim: Int = android.R.anim.slide_out_right
    ) {
        beginTransaction()
            .setCustomAnimations(enterAnim, exitAnim, popEnterAnim, popExitAnim)
            .replace(containerId, fragment)
            .commit()
    }


    fun showLoadingDialog(context: Context) {
        if (loadingDialog?.isShowing == true) return

        loadingDialog = Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setCancelable(false)

            val view = LayoutInflater.from(context).inflate(R.layout.loading_view, null)
            setContentView(view)

            window?.setLayout(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            // ✅ Load GIF using Glide
            val loadingImg = view.findViewById<ImageView>(R.id.loadingImg)
            Glide.with(context)
                .asGif()
                .load(R.drawable.loading_spinner) // make sure spinner.gif is in drawable
                .into(loadingImg)
        }

        loadingDialog?.show()
    }


    fun hideLoadingDialog() {
        loadingDialog?.dismiss()
        loadingDialog = null
    }

    fun generateChatId(senderId: String, receiverId: String): String {
        return if (senderId < receiverId) "$senderId-$receiverId" else "$receiverId-$senderId"
    }

    private lateinit var scaleAnimatorX: ObjectAnimator
    private lateinit var scaleAnimatorY: ObjectAnimator
    fun startButtonAnimation(view: View) {
        scaleAnimatorX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.2f).apply {
            duration = 300
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            start()
        }

        scaleAnimatorY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.2f).apply {
            duration = 300
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            start()
        }
    }
    fun stopButtonAnimation(view: View) {
        scaleAnimatorX.cancel()
        scaleAnimatorY.cancel()
        view.scaleX = 1f
        view.scaleY = 1f
    }


}