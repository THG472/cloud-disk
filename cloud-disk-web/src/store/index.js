import Vue from 'vue';
import Vuex from 'vuex';

Vue.use(Vuex);

export default new Vuex.Store({
  state: {
    user: JSON.parse(sessionStorage.getItem('diskUser') || 'null'),
    currentTab: 'personal',
    personalBreadcrumb: [],
    publicBreadcrumb: []
  },
  mutations: {
    SET_USER(state, user) {
      state.user = user;
      if (user) {
        sessionStorage.setItem('diskUser', JSON.stringify(user));
      } else {
        sessionStorage.removeItem('diskUser');
      }
    },
    SET_CURRENT_TAB(state, tab) {
      state.currentTab = tab;
    },
    SET_PERSONAL_BREADCRUMB(state, breadcrumb) {
      state.personalBreadcrumb = breadcrumb;
    },
    SET_PUBLIC_BREADCRUMB(state, breadcrumb) {
      state.publicBreadcrumb = breadcrumb;
    }
  },
  actions: {
    login({ commit }, user) {
      commit('SET_USER', user);
    },
    logout({ commit }) {
      commit('SET_USER', null);
      commit('SET_CURRENT_TAB', 'personal');
      commit('SET_PERSONAL_BREADCRUMB', []);
      commit('SET_PUBLIC_BREADCRUMB', []);
    }
  },
  getters: {
    user: state => state.user,
    userId: state => state.user ? state.user.id : null,
    currentTab: state => state.currentTab,
    personalBreadcrumb: state => state.personalBreadcrumb,
    publicBreadcrumb: state => state.publicBreadcrumb
  }
});
