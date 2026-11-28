import React from 'react'

interface State { hasError: boolean }

/** Last line of defence: a render error shows a recovery screen instead of a blank page. */
export default class ErrorBoundary extends React.Component<{ children: React.ReactNode }, State> {
  state: State = { hasError: false }
  static getDerivedStateFromError(): State { return { hasError: true } }
  componentDidCatch(error: unknown) { console.error('Unhandled UI error', error) }
  render() {
    if (!this.state.hasError) return this.props.children
    return (
      <div className="min-h-screen flex flex-col items-center justify-center gap-4 text-center px-6">
        <h1 className="text-2xl font-display font-semibold">Something went wrong</h1>
        <p className="text-foam-500 max-w-sm">An unexpected error occurred. Reloading usually fixes it.</p>
        <button className="btn-primary" onClick={() => window.location.reload()}>Reload</button>
      </div>
    )
  }
}
