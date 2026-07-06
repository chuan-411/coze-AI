import axios from "axios";

const instance = axios.create({
  baseURL: "/api",
  timeout: 10000,
});

instance.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem("token");
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  },
);

instance.interceptors.response.use(
  (response) => {
    return response;
  },
  (error) => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      window.location.href = "/login";
    }
    return Promise.reject(error);
  },
);

export default instance;

export const checkBatchFavorites = async (restaurantIds) => {
  try {
    if (!restaurantIds || restaurantIds.length === 0) {
      return [];
    }
    const res = await instance.get("/favorites/batch-check", {
      params: { restaurantIds: restaurantIds.join(",") },
    });
    if (res.data.code === 200) {
      return res.data.data || [];
    }
  } catch (error) {
    console.error("批量检查收藏失败", error);
  }
  return [];
};
