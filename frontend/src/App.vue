<script setup>
import { ref } from 'vue'

const msg = ref('Welcome to TDS Dashboard - Vue 3 Framework Prepared!')
</script>

<template>
  <div>
    <h1>{{ msg }}</h1>
    <p>前端大屏面板架构已准备完毕。</p>
  </div>
</template>

<style scoped>
h1 {
  color: #42b883;
}
</style>
