import React from 'react'
import { BrowserRouter, Routes, Route } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Layout from './components/layout/Layout'
import Dashboard from './pages/Dashboard'
import Channels from './pages/Channels'
import Keys from './pages/Keys'
import Logs from './pages/Logs'
import Providers from './pages/Providers'
import Models from './pages/Models'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
})

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<Layout><Dashboard /></Layout>} />
          <Route path="/providers" element={<Layout><Providers /></Layout>} />
          <Route path="/models" element={<Layout><Models /></Layout>} />
          <Route path="/channels" element={<Layout><Channels /></Layout>} />
          <Route path="/keys" element={<Layout><Keys /></Layout>} />
          <Route path="/logs" element={<Layout><Logs /></Layout>} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  )
}

export default App
