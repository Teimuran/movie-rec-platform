import { Component } from 'react';
import type { ErrorInfo, ReactNode } from 'react';
import { AlertTriangle, RotateCcw } from 'lucide-react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
}

export default class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false };

  static getDerivedStateFromError(): State {
    return { hasError: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('Ошибка интерфейса', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <main className="mx-auto flex min-h-[60vh] max-w-3xl items-center justify-center px-4 py-16">
          <div className="glass-panel w-full p-8 text-center">
            <AlertTriangle className="mx-auto h-10 w-10 text-cinema-amber" />
            <h1 className="mt-4 text-2xl font-semibold text-white">Что-то пошло не так</h1>
            <p className="mt-3 text-sm leading-6 text-cinema-muted">
              Интерфейс столкнулся с неожиданной ошибкой. Попробуйте перезагрузить страницу —
              ваши списки и комнаты сохранены на сервере.
            </p>
            <button
              type="button"
              className="btn-primary mt-6"
              onClick={() => window.location.reload()}
            >
              <RotateCcw className="h-4 w-4" />
              Перезагрузить страницу
            </button>
          </div>
        </main>
      );
    }

    return this.props.children;
  }
}
