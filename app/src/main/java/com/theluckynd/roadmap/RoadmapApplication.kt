package com.theluckynd.roadmap

import android.app.Application
import com.theluckynd.roadmap.data.RoadmapRepository

class RoadmapApplication : Application() {
    val repository: RoadmapRepository by lazy {
        RoadmapRepository.getInstance(this)
    }
}
