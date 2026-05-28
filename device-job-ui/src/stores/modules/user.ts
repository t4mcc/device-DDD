import { defineStore } from "pinia";
import { UserState } from "@/stores/interface";
import piniaPersistConfig from "@/stores/helper/persist";

export const useUserStore = defineStore({
  id: "geeker-user",
  state: (): UserState => ({
    token: "",
    userInfo: { name: "Admin" }
  }),
  getters: {
    isLoggedIn: state => !!state.token
  },
  actions: {
    // Set Token（RuoYi 使用 Session，token 仅用作前端登录状态标记）
    setToken(token: string) {
      this.token = token;
    },
    // Set UserInfo
    setUserInfo(userInfo: UserState["userInfo"]) {
      this.userInfo = userInfo;
    }
  },
  persist: piniaPersistConfig("geeker-user")
});
