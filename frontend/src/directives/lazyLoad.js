const lazyLoad = {
  /**
   * 懒加载指令
   * 
   * 当图片进入视口时，加载图片资源，避免初始加载时的性能问题。
   * 
   * @param el     图片元素
   * @param binding 指令绑定的值，包含图片的 src 属性
   */
  mounted(el, binding) {
    const options = {
      root: null,
      rootMargin: '0px',
      threshold: 0.1
    }

    const observer = new IntersectionObserver((entries) => {
      /**
       * 处理图片进入视口的事件
       * 
       * 当图片进入视口时，加载图片资源，避免初始加载时的性能问题。
       * 
       * @param entries 交集观察器返回的图片元素数组
       */
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          const img = entry.target
          const src = binding.value
          img.src = src
          observer.unobserve(img)
        }
      })
    }, options)

    /**
     * 初始化时，观察图片元素
     * 
     * 确保图片元素在页面加载时被观察，及时加载图片资源。
     */
    observer.observe(el)
    /**
     * 存储交集观察器实例，方便后续断开观察
     */
    el._observer = observer
  },
  /**
   * 组件卸载时，断开交集观察器
   * 
   * 确保在组件卸载时，图片元素的交集观察器被移除，避免内存泄漏。
   */
  unmounted(el) {
    if (el._observer) {
      el._observer.disconnect()
    }
  }
}

export default lazyLoad