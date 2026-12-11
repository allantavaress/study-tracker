import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'
import { clearApiCache } from '../api/responseCache'

afterEach(() => {
  cleanup()
  localStorage.clear()
  clearApiCache()
})
