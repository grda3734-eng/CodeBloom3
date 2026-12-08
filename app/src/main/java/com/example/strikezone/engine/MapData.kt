package com.example.strikezone.engine

import com.example.strikezone.model.MapId

object MapData {
    fun buildMap(mapId: MapId): MapBuildResult {
        return when (mapId) {
            MapId.NUKETOWN -> buildNuketownMap()
            MapId.CARGO -> buildCargoMap()
            MapId.KILLHOUSE -> buildKillhouseMap()
            MapId.BAZAAR -> buildBazaarMap()
        }
    }
}
