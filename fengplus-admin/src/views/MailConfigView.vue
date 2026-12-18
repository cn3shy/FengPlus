<template>
  <div class="mail-settings">
    <div class="section-heading">
      <div>
        <h2>订单通知邮件</h2>
        <p>用户下单后，系统把订单通知发送到下方配置的全局接收邮箱。该邮箱由管理员自行设置，不要求是 FengPlus 用户或管理员账号。</p>
      </div>
      <el-tag :type="config.enabled ? 'success' : 'info'" effect="plain">
        {{ config.enabled ? '服务已启用' : '服务未启用' }}
      </el-tag>
    </div>

    <el-alert
      v-if="errorMessage"
      :title="errorMessage"
      type="error"
      show-icon
      :closable="false"
    />

    <el-form v-loading="loading" label-position="top" class="mail-form" @submit.prevent="save">
      <div class="form-grid">
        <el-form-item label="接收通知的系统邮箱" required class="span-two">
          <el-input
            v-model="form.recipientAddress"
            type="email"
            maxlength="255"
            placeholder="admin@example.com"
          >
            <template #prefix><el-icon><Message /></el-icon></template>
          </el-input>
          <p class="field-help">普通兑换或小蜜蜂祈愿生成订单后，新订单提醒统一发送到这里；这里是收件人，不是 SMTP 登录账号。</p>
        </el-form-item>

        <el-form-item label="服务状态">
          <el-switch
            v-model="form.enabled"
            active-text="启用发送"
            inactive-text="暂停发送"
            inline-prompt
          />
          <p class="field-help">暂停后仍可保存配置，新订单不会发送通知邮件。</p>
        </el-form-item>

        <el-form-item label="加密方式" required>
          <el-select v-model="form.securityMode" style="width: 100%">
            <el-option label="STARTTLS（常用，端口 587）" value="STARTTLS" />
            <el-option label="SSL/TLS（常用，端口 465）" value="SSL" />
            <el-option label="不加密（仅限可信内网）" value="NONE" />
          </el-select>
        </el-form-item>

        <el-form-item label="SMTP 服务器" required>
          <el-input v-model="form.host" maxlength="255" placeholder="例如 smtp.example.com" />
        </el-form-item>

        <el-form-item label="端口" required>
          <el-input-number
            v-model="form.port"
            :min="1"
            :max="65535"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="登录账号" required>
          <el-input
            v-model="form.username"
            maxlength="255"
            autocomplete="off"
            placeholder="通常是完整邮箱地址"
          />
        </el-form-item>

        <el-form-item label="密码或授权码">
          <el-input
            v-model="form.password"
            type="password"
            maxlength="1024"
            autocomplete="new-password"
            show-password
            :placeholder="config.passwordConfigured ? '已设置，留空表示不修改' : '请输入 SMTP 密码或授权码'"
          />
        </el-form-item>

        <el-form-item label="发件邮箱" required>
          <el-input v-model="form.fromAddress" maxlength="255" placeholder="noreply@example.com" />
        </el-form-item>

        <el-form-item label="发件人名称">
          <el-input v-model="form.fromName" maxlength="128" placeholder="FengPlus 养成日记" />
        </el-form-item>
      </div>

      <div class="save-row">
        <span v-if="config.updatedAt">最近保存：{{ formatTime(config.updatedAt) }}</span>
        <el-button type="primary" :loading="saving" native-type="submit">保存邮箱配置</el-button>
      </div>
    </el-form>

    <div class="test-section">
      <div>
        <h3>发送测试邮件</h3>
        <p>使用已保存并启用的配置发送一封测试邮件，不会创建订单邮件记录。</p>
      </div>
      <div class="test-row">
        <el-input
          v-model="testRecipient"
          type="email"
          maxlength="255"
          placeholder="收件邮箱"
          @keyup.enter="testMail"
        />
        <el-button
          :loading="testing"
          :disabled="!config.enabled || !testRecipient.trim()"
          @click="testMail"
        >
          发送测试邮件
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchMailConfig, saveMailConfig, sendTestMail } from '@/api'

const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const errorMessage = ref('')
const testRecipient = ref('')
const config = reactive({
  enabled: false,
  passwordConfigured: false,
  updatedAt: '',
})
const form = reactive({
  enabled: false,
  host: '',
  port: 587,
  securityMode: 'STARTTLS',
  username: '',
  password: '',
  fromAddress: '',
  fromName: '',
  recipientAddress: '',
})

function applyConfig(data = {}) {
  Object.assign(config, {
    enabled: Boolean(data.enabled),
    passwordConfigured: Boolean(data.passwordConfigured),
    updatedAt: data.updatedAt || '',
  })
  Object.assign(form, {
    enabled: config.enabled,
    host: data.host || '',
    port: Number(data.port) || 587,
    securityMode: data.securityMode || 'STARTTLS',
    username: data.username || '',
    password: '',
    fromAddress: data.fromAddress || '',
    fromName: data.fromName || '',
    recipientAddress: data.recipientAddress || '',
  })
  if (!testRecipient.value) testRecipient.value = data.recipientAddress || ''
}

function validateForm() {
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.recipientAddress.trim())) return '请输入正确的通知接收邮箱'
  if (!form.host.trim()) return '请输入 SMTP 服务器'
  if (!form.port || form.port < 1 || form.port > 65535) return '请输入正确的 SMTP 端口'
  if (!form.username.trim()) return '请输入 SMTP 登录账号'
  if (!config.passwordConfigured && !form.password.trim()) return '请输入 SMTP 密码或授权码'
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.fromAddress.trim())) return '请输入正确的发件邮箱'
  return ''
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    applyConfig(await fetchMailConfig())
  } catch (error) {
    errorMessage.value = error.message || '加载邮箱配置失败'
  } finally {
    loading.value = false
  }
}

async function save() {
  const validation = validateForm()
  if (validation) {
    ElMessage.warning(validation)
    return
  }
  saving.value = true
  try {
    const result = await saveMailConfig({ ...form, password: form.password.trim() })
    applyConfig(result)
    ElMessage.success(form.enabled ? '邮箱配置已保存并启用' : '邮箱配置已保存，当前未启用')
  } catch (error) {
    ElMessage.error(error.message || '保存邮箱配置失败')
  } finally {
    saving.value = false
  }
}

async function testMail() {
  const recipient = testRecipient.value.trim()
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(recipient)) {
    ElMessage.warning('请输入正确的测试收件邮箱')
    return
  }
  testing.value = true
  try {
    await sendTestMail(recipient)
    ElMessage.success('测试邮件已发送，请检查收件邮箱')
  } catch (error) {
    ElMessage.error(error.message || '测试邮件发送失败')
  } finally {
    testing.value = false
  }
}

function formatTime(value) {
  return String(value).replace('T', ' ').slice(0, 16)
}

watch(() => form.securityMode, (mode) => {
  if (mode === 'SSL' && form.port === 587) form.port = 465
  if (mode === 'STARTTLS' && form.port === 465) form.port = 587
})

onMounted(load)
</script>

<style scoped>
.mail-settings {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.section-heading h2,
.test-section h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 780;
}

.section-heading p,
.test-section p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12.5px;
  line-height: 1.6;
}

.mail-form {
  max-width: 900px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 2px 22px;
}

.span-two {
  grid-column: 1 / -1;
}

.field-help {
  width: 100%;
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12px;
}

.save-row {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
  margin-top: 6px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.save-row span {
  color: var(--muted);
  font-size: 12.5px;
}

.test-section {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(320px, 0.8fr);
  align-items: center;
  gap: 20px;
  max-width: 900px;
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--surface-soft);
}

.test-row {
  display: flex;
  gap: 10px;
}

@media (max-width: 760px) {
  .form-grid,
  .test-section {
    grid-template-columns: 1fr;
  }

  .test-row {
    flex-wrap: wrap;
  }
}
</style>
