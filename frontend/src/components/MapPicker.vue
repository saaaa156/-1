<template>
  <div class="map-picker">
    <!-- 搜索框 -->
    <div class="search-bar">
      <el-input
        v-model="searchText"
        placeholder="搜索地址（如：北京市朝阳区）"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #append>
          <el-button :icon="Search" @click="handleSearch" />
        </template>
      </el-input>
    </div>

    <!-- 地图容器 -->
    <div ref="mapContainer" class="map-container"></div>

    <!-- 经纬度输入 -->
    <el-row :gutter="12" class="coord-row">
      <el-col :span="12">
        <el-input v-model.number="innerValue.longitude" placeholder="经度（如 116.397428）" @change="handleManualInput">
          <template #prepend>经度</template>
        </el-input>
      </el-col>
      <el-col :span="12">
        <el-input v-model.number="innerValue.latitude" placeholder="纬度（如 39.90923）" @change="handleManualInput">
          <template #prepend>纬度</template>
        </el-input>
      </el-col>
    </el-row>

    <!-- 当前选中地址 -->
    <div v-if="currentAddress" class="address-info">
      <el-tag type="info" size="small">
        <el-icon><Location /></el-icon>
        {{ currentAddress }}
      </el-tag>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { Search, Location } from '@element-plus/icons-vue'
import AMapLoader from '@amap/amap-jsapi-loader'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({ longitude: 116.397428, latitude: 39.90923 }),
  },
})
const emit = defineEmits(['update:modelValue'])

const mapContainer = ref(null)
const searchText = ref('')
const currentAddress = ref('')

let mapInstance = null
let markerInstance = null
let geocoderInstance = null
let placeSearchInstance = null

const innerValue = reactive({
  longitude: props.modelValue?.longitude || 116.397428,
  latitude: props.modelValue?.latitude || 39.90923,
})

// 监听外部 modelValue 变化
watch(
  () => props.modelValue,
  (val) => {
    if (val) {
      innerValue.longitude = val.longitude || innerValue.longitude
      innerValue.latitude = val.latitude || innerValue.latitude
      // 更新地图标记
      if (mapInstance && markerInstance) {
        const pos = [innerValue.longitude, innerValue.latitude]
        markerInstance.setPosition(pos)
        mapInstance.setCenter(pos)
      }
    }
  },
  { deep: true },
)

// 发送坐标变更
const emitChange = () => {
  emit('update:modelValue', {
    longitude: Number(innerValue.longitude),
    latitude: Number(innerValue.latitude),
  })
}

// 更新标记位置
const updateMarker = (lng, lat) => {
  innerValue.longitude = lng
  innerValue.latitude = lat
  if (markerInstance) {
    markerInstance.setPosition([lng, lat])
  }
  emitChange()
  // 逆地理编码获取地址
  if (geocoderInstance) {
    geocoderInstance.getAddress([lng, lat], (status, result) => {
      if (status === 'complete' && result.regeocode) {
        currentAddress.value = result.regeocode.formattedAddress
      }
    })
  }
}

// 手动输入经纬度
const handleManualInput = () => {
  const lng = Number(innerValue.longitude)
  const lat = Number(innerValue.latitude)
  if (isNaN(lng) || isNaN(lat) || lng < -180 || lng > 180 || lat < -90 || lat > 90) {
    ElMessage.warning('请输入有效的经纬度（经度 -180~180，纬度 -90~90）')
    return
  }
  if (mapInstance) {
    mapInstance.setCenter([lng, lat])
    mapInstance.setZoom(15)
  }
  updateMarker(lng, lat)
}

// 搜索地址
const handleSearch = () => {
  if (!searchText.value.trim()) return
  if (!placeSearchInstance) {
    ElMessage.warning('地图搜索服务未就绪')
    return
  }
  placeSearchInstance.search(searchText.value, (status, result) => {
    if (status === 'complete' && result.poiList && result.poiList.pois.length > 0) {
      const poi = result.poiList.pois[0]
      const lng = poi.location.lng
      const lat = poi.location.lat
      mapInstance.setCenter([lng, lat])
      mapInstance.setZoom(15)
      updateMarker(lng, lat)
      currentAddress.value = poi.name + '（' + poi.address + '）'
    } else {
      ElMessage.warning('未找到相关地址')
    }
  })
}

// 初始化地图
const initMap = async () => {
  const amapKey = import.meta.env.VITE_AMAP_KEY
  if (!amapKey) {
    ElMessage.error('未配置高德地图 Key，请在 .env 文件中设置 VITE_AMAP_KEY')
    return
  }

  try {
    window._AMapSecurityConfig = {
      securityJsCode: '', // 如需安全密钥可在此配置
    }

    const AMap = await AMapLoader.load({
      key: amapKey,
      version: '2.0',
      plugins: ['AMap.Geocoder', 'AMap.PlaceSearch', 'AMap.AutoComplete'],
    })

    await nextTick()

    // 创建地图实例
    mapInstance = new AMap.Map(mapContainer.value, {
      zoom: 13,
      center: [innerValue.longitude, innerValue.latitude],
      mapStyle: 'amap://styles/normal',
    })

    // 创建标记
    markerInstance = new AMap.Marker({
      position: [innerValue.longitude, innerValue.latitude],
      draggable: true,
      animation: 'AMAP_ANIMATION_DROP',
    })
    mapInstance.add(markerInstance)

    // 标记拖拽结束事件
    markerInstance.on('dragend', (e) => {
      const pos = markerInstance.getPosition()
      updateMarker(pos.lng, pos.lat)
    })

    // 地图点击事件
    mapInstance.on('click', (e) => {
      updateMarker(e.lnglat.lng, e.lnglat.lat)
    })

    // 初始化逆地理编码
    geocoderInstance = new AMap.Geocoder({
      radius: 1000,
      extensions: 'all',
    })

    // 初始化搜索服务 - 使用 AutoComplete + Geocoder 组合
    const autoComplete = new AMap.AutoComplete({
      city: '全国',
    })
    
    placeSearchInstance = {
      search: (keyword, callback) => {
        autoComplete.search(keyword, (status, result) => {
          if (status === 'complete' && result.tips && result.tips.length > 0) {
            // 找到第一个有坐标的结果
            const tip = result.tips.find(t => t.location)
            if (tip && tip.location) {
              callback('complete', {
                poiList: {
                  pois: [{
                    location: tip.location,
                    name: tip.name,
                    address: tip.address || tip.district,
                  }]
                }
              })
            } else {
              callback('no_data', null)
            }
          } else {
            callback('no_data', null)
          }
        })
      }
    }

    // 获取初始位置地址
    geocoderInstance.getAddress([innerValue.longitude, innerValue.latitude], (status, result) => {
      if (status === 'complete' && result.regeocode) {
        currentAddress.value = result.regeocode.formattedAddress
      }
    })
  } catch (error) {
    console.error('高德地图加载失败:', error)
    ElMessage.error('地图加载失败，请检查网络连接和 API Key 配置')
  }
}

onMounted(() => {
  initMap()
})

onBeforeUnmount(() => {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
  }
})
</script>

<style scoped>
.map-picker {
  width: 100%;
}

.search-bar {
  margin-bottom: 10px;
}

.map-container {
  width: 100%;
  height: 350px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
  overflow: hidden;
}

.coord-row {
  margin-top: 10px;
}

.address-info {
  margin-top: 8px;
}

.address-info .el-tag {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
