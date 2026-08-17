const { defineConfig } = require('@vue/cli-service');
module.exports = defineConfig({
  publicPath: '/cloud-disk-web/',
  transpileDependencies: true,
  devServer: {
    port: 8081,
    proxy: {
      '/cloud-disk/api': {
        target: 'http://localhost:8089',
        changeOrigin: true
      },
      '/cloud-disk/uploads': {
        target: 'http://localhost:8089',
        changeOrigin: true
      }
    }
  }
});
