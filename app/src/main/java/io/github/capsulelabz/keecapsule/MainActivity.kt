package io.github.capsulelabz.keecapsule

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import io.github.capsulelabz.keecapsule.ui.util.applySecureFlag

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.applySecureFlag()
        setContentView(R.layout.activity_main)
    }
}
