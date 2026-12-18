<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>设置</h1>
        <p>管理商城祈愿活动与订单通知邮件。各配置独立保存，互不影响。</p>
      </div>
    </div>

    <section class="panel settings-panel">
      <el-tabs v-model="activeTab" class="settings-tabs" @tab-change="changeTab">
        <el-tab-pane label="祈愿配置" name="gacha">
          <GachaConfigView />
        </el-tab-pane>
        <el-tab-pane label="邮箱配置" name="mail">
          <MailConfigView />
        </el-tab-pane>
      </el-tabs>
    </section>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import GachaConfigView from './GachaConfigView.vue'
import MailConfigView from './MailConfigView.vue'

const route = useRoute()
const router = useRouter()
const activeTab = ref(route.query.tab === 'mail' ? 'mail' : 'gacha')

watch(() => route.query.tab, (tab) => {
  activeTab.value = tab === 'mail' ? 'mail' : 'gacha'
})

function changeTab(tab) {
  router.replace({ name: 'settings', query: { tab } })
}
</script>

<style scoped>
.settings-panel {
  padding: 4px 22px 24px;
}

.settings-tabs :deep(.el-tabs__header) {
  margin-bottom: 22px;
}

.settings-tabs :deep(.el-tabs__item) {
  min-width: 112px;
  font-weight: 700;
}
</style>
