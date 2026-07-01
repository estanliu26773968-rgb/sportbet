<template>

  <el-carousel

    class="home-banner"

    height="200px"

    :interval="5000"

    arrow="hover"

    indicator-position="outside"

  >

    <el-carousel-item v-for="item in banners" :key="item.id">

      <router-link class="banner-slide" :class="`banner-slide--${item.accent}`" :to="item.to">

        <StaticImage

          v-if="item.imagePath"

          :src="item.imagePath"

          fallback="image"

          alt=""

          class="banner-slide__image"

        />

        <div class="banner-content">

          <h3 class="banner-title">{{ item.title }}</h3>

          <p class="banner-subtitle">{{ item.subtitle }}</p>

          <span class="banner-cta">立即进入 →</span>

        </div>

      </router-link>

    </el-carousel-item>

  </el-carousel>

</template>



<script setup>

import StaticImage from '@/components/StaticImage.vue'

import { HOME_BANNERS } from '@/data/homeBanners'



const banners = HOME_BANNERS

</script>



<style scoped lang="scss">

.home-banner {

  border-radius: calc(var(--border-radius) + 4px);

  overflow: hidden;

}



.banner-slide {

  position: relative;

  display: flex;

  align-items: center;

  height: 100%;

  padding: 32px 40px;

  text-decoration: none;

  border-radius: calc(var(--border-radius) + 4px);

  overflow: hidden;

  transition: opacity 0.2s;



  &:hover {

    opacity: 0.95;

  }



  &--sports {

    background:

      linear-gradient(135deg, rgba(0, 231, 1, 0.15), transparent 60%),

      var(--bg-card);

  }



  &--casino {

    background:

      linear-gradient(135deg, rgba(99, 102, 241, 0.2), transparent 60%),

      var(--bg-card);

  }



  &--wallet {

    background:

      linear-gradient(135deg, rgba(245, 158, 11, 0.15), transparent 60%),

      var(--bg-card);

  }

}



.banner-slide__image {

  position: absolute;

  inset: 0;

  width: 100%;

  height: 100%;

  object-fit: cover;

  opacity: 0.28;

}



.banner-content {

  position: relative;

  z-index: 1;

  max-width: 480px;

}



.banner-title {

  margin: 0 0 8px;

  font-size: 26px;

  font-weight: 700;

  color: var(--text-primary);

}



.banner-subtitle {

  margin: 0 0 16px;

  font-size: 14px;

  color: var(--text-secondary);

}



.banner-cta {

  font-size: 14px;

  font-weight: 600;

  color: var(--color-success);

}



:deep(.el-carousel__button) {

  background-color: var(--text-secondary);

}



:deep(.el-carousel__indicator.is-active .el-carousel__button) {

  background-color: var(--color-success);

}

</style>


