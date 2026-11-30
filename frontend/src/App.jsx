import { AuthProvider } from './context/AuthContext.jsx'
import { CartProvider } from './context/CartContext.jsx'
import AppRouter from './routes/AppRouter.jsx'
import AvisoErrorApi from './components/common/AvisoErrorApi.jsx'

export default function App() {
  return (
    <AuthProvider>
      <CartProvider>
        <AppRouter />
        <AvisoErrorApi />
      </CartProvider>
    </AuthProvider>
  )
}
