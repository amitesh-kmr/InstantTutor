import React, { useState } from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter, Link, Route, Routes, useNavigate } from 'react-router-dom';
import App from './App';
import './styles.css';

// Authentication is intentionally session-only for this screen: a full page refresh starts a new login session.
localStorage.removeItem('instantTutorToken');
localStorage.removeItem('instantTutorRole');
localStorage.removeItem('instantTutorName');

function Layout() {
  const navigate = useNavigate();
  const [authenticated, setAuthenticated] = useState(Boolean(localStorage.getItem('instantTutorToken')));

  React.useEffect(() => {
    const syncAuthentication = () => {
      setAuthenticated(Boolean(localStorage.getItem('instantTutorToken')));
    };
    window.addEventListener('instantTutorAuthChanged', syncAuthentication);
    window.addEventListener('storage', syncAuthentication);
    return () => {
      window.removeEventListener('instantTutorAuthChanged', syncAuthentication);
      window.removeEventListener('storage', syncAuthentication);
    };
  }, []);

  function signOut() {
    localStorage.removeItem('instantTutorToken');
    localStorage.removeItem('instantTutorRole');
    localStorage.removeItem('instantTutorName');
    window.dispatchEvent(new CustomEvent('instantTutorAuthChanged'));
    setAuthenticated(false);
    navigate('/');
  }

  function brandDestination() {
    return authenticated ? '/dashboard' : '/';
  }

  return <>
    <nav>
      <Link to={brandDestination()}>Instant Tutor</Link>
      <div>
        {authenticated ? (
          <div className="nav-actions">
            <Link to="/dashboard">Dashboard</Link>
            <button type="button" onClick={signOut}>Log out</button>
          </div>
        ) : (
          <div className="nav-actions">
            <Link to="/login">Sign in</Link>
            <Link to="/register">Register</Link>
          </div>
        )}
      </div>
    </nav>
    <Routes><Route path="/*" element={<App />} /></Routes>
  </>;
}

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode><BrowserRouter><Layout /></BrowserRouter></React.StrictMode>
);

