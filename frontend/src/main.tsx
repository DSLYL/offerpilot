import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App as AntApp, ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import './index.css'
import App from './App.tsx'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider
      locale={zhCN}
      theme={{
        token: {
          colorPrimary: '#4F46E5',
          colorSuccess: '#10B981',
          colorInfo: '#4F46E5',
          colorWarning: '#F59E0B',
          colorError: '#EF4444',
          borderRadius: 8,
          borderRadiusLG: 10,
          borderRadiusSM: 6,
          fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
          fontSize: 14,
          colorText: '#1E293B',
          colorTextSecondary: '#64748B',
          colorTextTertiary: '#94A3B8',
          colorBgLayout: '#F8FAFC',
          colorBgContainer: '#FFFFFF',
          colorBgElevated: '#FFFFFF',
          colorBorder: '#E2E8F0',
          colorBorderSecondary: '#F1F5F9',
          boxShadow: '0 1px 2px 0 rgba(0,0,0,.03), 0 1px 6px -1px rgba(0,0,0,.02), 0 2px 4px 0 rgba(0,0,0,.02)',
          boxShadowSecondary: '0 1px 2px 0 rgba(0,0,0,.05)',
          boxShadowTertiary: '0 4px 16px -4px rgba(0,0,0,.06), 0 2px 8px -2px rgba(0,0,0,.04)',
          lineHeight: 1.6,
          controlHeight: 36,
          controlHeightLG: 42,
          paddingContentHorizontal: 16,
          paddingContentVertical: 12,
          fontSizeLG: 16,
          fontSizeHeading2: 22,
          fontSizeHeading3: 18,
          fontSizeHeading4: 16,
          wireframe: false,
        },
        components: {
          Button: {
            borderRadius: 8,
            controlHeight: 36,
            controlHeightLG: 42,
            primaryShadow: 'none',
            fontWeight: 500,
          },
          Card: {
            paddingLG: 20,
            borderRadiusLG: 10,
          },
          Tag: {
            borderRadius: 4,
          },
          Input: {
            borderRadius: 8,
            activeShadow: 'none',
            paddingBlock: 8,
          },
          Select: {
            borderRadius: 8,
          },
          Modal: {
            borderRadius: 12,
          },
          Drawer: {
            borderRadius: 0,
            paddingLG: 24,
          },
          Collapse: {
            borderRadius: 8,
            contentPadding: '16px 20px',
            headerPadding: '12px 20px',
          },
          Statistic: {
            contentFontSize: 28,
          },
          Badge: {
            dotSize: 8,
          },
          Tabs: {
            horizontalMargin: '0',
            cardPadding: '8px 14px',
          },
        },
      }}
    >
      <AntApp>
        <App />
      </AntApp>
    </ConfigProvider>
  </StrictMode>,
)
