import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter, ScrollRestoration } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { App } from '@/App'
import { createQueryClient } from '@/lib/queryClient'
import '@/index.css'

// New pages open at the top, and going back returns to the same place in the list.
const page = (
  <>
    <App />
    <ScrollRestoration />
  </>
)
const router = createBrowserRouter([{ path: '*', element: page }])

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={createQueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>
  </StrictMode>,
)
