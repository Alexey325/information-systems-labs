import { ThemeProvider, CssBaseline } from '@mui/material';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import theme from './theme';
import { AuthProvider } from './auth/AuthContext';
import RequireAuth from './auth/RequireAuth';
import RequireAdmin from './auth/RequireAdmin';
import Layout from './components/Layout';
import AuthLayout from './components/AuthLayout';
import LoginPage from './pages/Auth/LoginPage';
import RegisterPage from './pages/Auth/RegisterPage';
import LabWorksPage from './pages/LabWorks/LabWorksPage';
import DisciplinesPage from './pages/Disciplines/DisciplinesPage';
import LocationsPage from './pages/Locations/LocationsPage';
import PeoplePage from './pages/People/PeoplePage';
import SpecialOperationsPage from './pages/SpecialOperationsPage';
import UsersPage from './pages/Users/UsersPage';

function App() {
    return (
        <ThemeProvider theme={theme}>
            <CssBaseline />
            <BrowserRouter>
                <AuthProvider>
                    <Routes>
                        {/* открытые страницы — своя шапка без вкладок */}
                        <Route element={<AuthLayout />}>
                            <Route path="/login" element={<LoginPage />} />
                            <Route
                                path="/register"
                                element={<RegisterPage />}
                            />
                        </Route>

                        {/* всё остальное — только для вошедших */}
                        <Route element={<RequireAuth />}>
                            <Route element={<Layout />}>
                                <Route path="/" element={<LabWorksPage />} />
                                <Route
                                    path="/disciplines"
                                    element={<DisciplinesPage />}
                                />
                                <Route
                                    path="/locations"
                                    element={<LocationsPage />}
                                />
                                <Route
                                    path="/people"
                                    element={<PeoplePage />}
                                />
                                <Route
                                    path="/special-operations"
                                    element={<SpecialOperationsPage />}
                                />
                                <Route element={<RequireAdmin />}>
                                    <Route
                                        path="/users"
                                        element={<UsersPage />}
                                    />
                                </Route>
                            </Route>
                        </Route>
                    </Routes>
                </AuthProvider>
            </BrowserRouter>
        </ThemeProvider>
    );
}

export default App;
