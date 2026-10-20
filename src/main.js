import Vue from 'vue'
import App from './App.vue'
import VueRouter from 'vue-router'
import router from './router/index.js'
import 'element-ui/lib/theme-chalk/index.css';
import {
  Row,
  Button,
  Form,
  FormItem,
  Input,
  Container,
  Aside,
  Main,
  Link,
  Message,
  PageHeader,
  Avatar,
  Tag,
  Menu,
  MenuItem,
  Submenu,
  Autocomplete,
  Popover,
  Empty,
  Col,
  Card,
  Dialog,
  Upload,
  Select,
  Option,
  InputNumber,
  Pagination,
  Rate,
  Loading,
  InfiniteScroll,
  Skeleton,
  SkeletonItem,
  Table,
  TableColumn,
  DatePicker,
  TimePicker,
  MessageBox,
} from 'element-ui';
import authStore from './authStore.js'

Vue.use(VueRouter);
Vue.use(Loading);
Vue.use(Row);
Vue.use(Rate);
Vue.use(Button);
Vue.use(Form);
Vue.use(FormItem);
Vue.use(Input);
Vue.use(Aside);
Vue.use(Main);
Vue.use(Container);
Vue.use(Link);
Vue.use(PageHeader);
Vue.use(Avatar);
Vue.use(Tag);
Vue.use(Menu);
Vue.use(MenuItem);
Vue.use(Submenu);
Vue.use(Autocomplete);
Vue.use(Popover);
Vue.use(Empty);
Vue.use(Col);
Vue.use(Card);
Vue.use(Dialog);
Vue.use(Upload);
Vue.use(Select);
Vue.use(Option);
Vue.use(InputNumber);
Vue.use(Skeleton);
Vue.use(SkeletonItem);
Vue.use(Pagination);
Vue.use(InfiniteScroll);
Vue.use(Table);
Vue.use(TableColumn);
Vue.use(DatePicker);
Vue.use(TimePicker);

Vue.config.productionTip = false

Vue.prototype.$message = Message;
Vue.prototype.$confirm = MessageBox.confirm;
Vue.prototype.$authStore = authStore

new Vue({
  render: h => h(App),
  router: router,

}).$mount('#app')