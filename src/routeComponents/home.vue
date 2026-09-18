<template>
  <filmList :show-add-film="false" />
</template>

<script>
import filmList from '@/routeComponents/filmList.vue'
export default {
  components:{filmList},
  created(){
    console.log("home created");
  }
}
</script>

<style>

</style>