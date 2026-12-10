import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Layout from './components/layout/Layout';
import RequireAuth from './components/layout/RequireAuth';
import ErrorBoundary from './components/layout/ErrorBoundary';
import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import MovieDetailPage from './pages/MovieDetailPage';
import PersonPage from './pages/PersonPage';
import CollectionPage from './pages/CollectionPage';
import UserListsPage from './pages/UserListsPage';
import RoomsHubPage from './pages/RoomsHubPage';
import RoomSessionPage from './pages/RoomSessionPage';
import NotFoundPage from './pages/NotFoundPage';

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ErrorBoundary>
          <Routes>
            <Route element={<Layout />}>
              <Route index element={<HomePage />} />
              <Route path="login" element={<LoginPage />} />
              <Route path="register" element={<RegisterPage />} />
              <Route path="movies/:id" element={<MovieDetailPage />} />
              <Route path="persons/:id" element={<PersonPage />} />
              <Route path="collections/:id" element={<CollectionPage />} />
              <Route element={<RequireAuth />}>
                <Route path="lists" element={<UserListsPage />} />
                <Route path="rooms" element={<RoomsHubPage />} />
                <Route path="rooms/:code" element={<RoomSessionPage />} />
              </Route>
              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Routes>
        </ErrorBoundary>
      </AuthProvider>
    </BrowserRouter>
  );
}
