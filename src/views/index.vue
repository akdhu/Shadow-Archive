<template>
  <div class="masterContainer">
    <welcomePage bg-image="./backgroundIMG.png" text="AKDHU" :animate="false" />
    <headerComponent />
    <router-view />
  </div>
</template>


<script>
import welcomePage from "@/components/welcomePage.vue";
import headerComponent from "@/components/headerComponent.vue";

export default {
  components: {
    welcomePage,
    headerComponent,
  },
};
</script>

<style scoped>
.masterContainer {
  height: 100vh;
  background-color: #000000;
}
</style>