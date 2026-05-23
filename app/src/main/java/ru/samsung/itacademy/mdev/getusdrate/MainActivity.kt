package ru.samsung.itacademy.mdev.getusdrate

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {
    lateinit var viewModel: MainViewModel
    lateinit var textRate: TextView
    lateinit var textRateJpy: TextView
    lateinit var textRateRub: TextView
    lateinit var textTargetRate: EditText
    lateinit var textDelta: EditText
    lateinit var rootView: View
    lateinit var recyclerHistory: RecyclerView
    val historyAdapter = RateHistoryAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        requestNotificationPermission()
        initViewModel()
        initView()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    fun initViewModel() {
        viewModel = ViewModelProvider(this).get(MainViewModel::class.java)

        viewModel.usdRate.observe(this) {
            textRate.text = "$it USD"
        }

        viewModel.fullRates.observe(this) { rates ->
            textRateJpy.text = "${rates["JPY"] ?: "---"} JPY"
            textRateRub.text = "${rates["RUB"] ?: "---"} RUB"
        }

        viewModel.historyItem.observe(this) { item ->
            historyAdapter.addItem(item)
            recyclerHistory.scrollToPosition(0)
        }

        viewModel.onCreate()
    }

    fun initView() {
        textRate = findViewById(R.id.textUsdRubRate)
        textRateJpy = findViewById(R.id.textJpyRate)
        textRateRub = findViewById(R.id.textRubRate)
        textTargetRate = findViewById(R.id.textTargetRate)
        textDelta = findViewById(R.id.textDelta)
        rootView = findViewById(R.id.rootView)

        recyclerHistory = findViewById(R.id.recyclerHistory)
        recyclerHistory.layoutManager = LinearLayoutManager(this)
        recyclerHistory.adapter = historyAdapter

        findViewById<Button>(R.id.btnRefresh).setOnClickListener {
            viewModel.onRefreshClicked()
        }

        findViewById<Button>(R.id.btnSubscribeToRate).setOnClickListener {
            val targetRate = textTargetRate.text.toString()
            val delta = textDelta.text.toString()
            val startRate = viewModel.usdRate.value

            if (targetRate.isNotEmpty() && startRate?.isNotEmpty() == true) {
                RateCheckService.stopService(this)
                RateCheckService.startService(this, startRate, targetRate, delta)
            } else if (targetRate.isEmpty()) {
                Snackbar.make(rootView, R.string.target_rate_empty, Snackbar.LENGTH_SHORT).show()
            } else if (startRate.isNullOrEmpty()) {
                Snackbar.make(rootView, R.string.current_rate_empty, Snackbar.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnStopService).setOnClickListener {
            RateCheckService.stopService(this)
            Snackbar.make(rootView, R.string.service_stopped, Snackbar.LENGTH_SHORT).show()
        }
    }
}
