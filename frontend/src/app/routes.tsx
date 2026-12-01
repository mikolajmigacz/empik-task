import { Navigate, Route, Routes, useParams } from 'react-router-dom'
import { ProductFormPage } from '../pages/ProductFormPage'
import { ProductListPage } from '../pages/ProductListPage'
import { AppLayout } from './AppLayout'

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path="/" element={<Navigate to="/products" replace />} />
        <Route path="/products" element={<ProductListPage />} />
        <Route path="/products/new" element={<ProductFormPage mode="create" />} />
        <Route path="/products/:id" element={<ProductEditRoute />} />
      </Route>
    </Routes>
  )
}

function ProductEditRoute() {
  const { id } = useParams()
  if (!id) {
    return <p role="alert">Missing product id</p>
  }
  return <ProductFormPage mode="edit" productId={id} />
}
