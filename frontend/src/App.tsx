import { FormEvent, useEffect, useState, Fragment } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { api } from './api';

interface Area {
  latitude: number;
  longitude: number;
  label: string;
}

export default function App() {
  const navigate = useNavigate();
  const location = useLocation();
    const [message, setMessage] = useState('');
    const [role, setRole] = useState(localStorage.getItem('instantTutorRole') || '');
    const [nearby, setNearby] = useState<any[]>([]);
    const [booking, setBooking] = useState<any>(null);
    const [bookingArea, setBookingArea] = useState<Area>({ latitude: 0, longitude: 0, label: '' });
    const [slotAvailability, setSlotAvailability] = useState({ available: false, checking: false, message: '' });
    const [myBookings, setMyBookings] = useState<any[]>([]);
    const [reschedulingId, setReschedulingId] = useState<string | null>(null);
    const [rescheduleStart, setRescheduleStart] = useState('');
    const [rescheduleEnd, setRescheduleEnd] = useState('');

    async function cancelBooking(bookingId: string) {
    if (!window.confirm('Cancel this booking?')) return;
    try {
      await api.post(`/bookings/${bookingId}/cancel`);
      setMessage('Booking cancelled');
      await loadMyBookings();
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Unable to cancel booking');
    }
    }

    function beginReschedule(booking: any) {
    setReschedulingId(booking.id);
    setRescheduleStart(new Date(booking.startTime).toISOString().slice(0, 16));
    setRescheduleEnd(new Date(booking.endTime).toISOString().slice(0, 16));
    }

    async function submitReschedule(bookingId: string) {
    if (!rescheduleStart || !rescheduleEnd) {
      setMessage('Select both reschedule start and end times');
      return;
    }
    try {
      await api.post(`/bookings/${bookingId}/reschedule`, {
        startTime: new Date(rescheduleStart).toISOString(),
        endTime: new Date(rescheduleEnd).toISOString()
      });
      setMessage('Booking rescheduled');
      setReschedulingId(null);
      setRescheduleStart('');
      setRescheduleEnd('');
      await loadMyBookings();
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Unable to reschedule booking');
    }
    }

  async function geocodeArea(area: string): Promise<Area | null> {
    const query = area.trim();
    if (query.length < 3) return null;

    try {
      const response = await fetch(
        `https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&addressdetails=1&q=${encodeURIComponent(query)}`,
        { headers: { Accept: 'application/json' } }
      );
      const results = await response.json();
      if (!Array.isArray(results) || results.length === 0) {
        setMessage('Area not found. Enter a neighborhood, city, or postal area and try again.');
        return null;
      }
      return {
        latitude: Number(results[0].lat),
        longitude: Number(results[0].lon),
        label: String(results[0].display_name)
      };
    } catch {
      setMessage('Unable to find this area. Check your internet connection and try again.');
      return null;
    }
  }

  function bookingPayload(form: HTMLFormElement, area: Area) {
    const values = Object.fromEntries(new FormData(form));
    return {
      childName: String(values.childName || ''),
      subject: String(values.subject || ''),
      latitude: area.latitude,
      longitude: area.longitude,
      startTime: values.startTime ? new Date(String(values.startTime)).toISOString() : '',
      endTime: values.endTime ? new Date(String(values.endTime)).toISOString() : '',
      radiusKm: 2,
      idempotencyKey: crypto.randomUUID()
    };
  }

  async function resolveBookingArea(form: HTMLFormElement) {
    const values = Object.fromEntries(new FormData(form));
    const area = await geocodeArea(String(values.area || ''));
    if (!area) {
      setBookingArea({ latitude: 0, longitude: 0, label: '' });
      setSlotAvailability({ available: false, checking: false, message: '' });
      return;
    }

    setBookingArea(area);
    setMessage(`Location resolved: ${area.label}`);
    await checkBookingAvailability(form, area);
  }

  async function checkBookingAvailability(form: HTMLFormElement, area?: Area) {
    const values = Object.fromEntries(new FormData(form));
    if (!values.subject || !values.area || !values.startTime || !values.endTime) {
      setSlotAvailability({ available: false, checking: false, message: '' });
      return;
    }

    let resolvedArea = area || bookingArea;
    if (!resolvedArea.latitude || !resolvedArea.longitude) {
      const geocoded = await geocodeArea(String(values.area));
      if (!geocoded) {
        setSlotAvailability({ available: false, checking: false, message: 'Enter a valid area' });
        return;
      }
      resolvedArea = geocoded;
      setBookingArea(geocoded);
    }

    setSlotAvailability(previous => ({ ...previous, checking: true, message: '' }));
    try {
      const payload = bookingPayload(form, resolvedArea);
      const { data } = await api.post('/bookings/check-availability', {
        childName: payload.childName,
        subject: payload.subject,
        latitude: payload.latitude,
        longitude: payload.longitude,
        startTime: payload.startTime,
        endTime: payload.endTime,
        radiusKm: 2
      });
      setSlotAvailability({
        available: Boolean(data.available),
        checking: false,
        message: String(data.message || '')
      });
    } catch (error: any) {
      setSlotAvailability({
        available: false,
        checking: false,
        message: error.response?.data?.error || 'Unable to check this time slot'
      });
    }
  }

  async function auth(event: FormEvent<HTMLFormElement>, mode: 'register' | 'login') {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const { data } = await api.post(`/auth/${mode}`, Object.fromEntries(form));
      localStorage.setItem('instantTutorToken', data.token);
      localStorage.setItem('instantTutorRole', data.role);
      localStorage.setItem('instantTutorName', data.name);
      window.dispatchEvent(new CustomEvent('instantTutorAuthChanged'));
      setRole(data.role);
      setMessage(`Welcome ${data.name}`);
      navigate('/dashboard');
    } catch (error: any) {
      setMessage(error.response?.data?.error || `${mode === 'register' ? 'Registration' : 'Sign in'} failed`);
    }
  }

  async function searchTutors(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const values = Object.fromEntries(form);
    const area = await geocodeArea(String(values.area || ''));
    if (!area) return;

    try {
      const { data } = await api.get('/tutors/nearby', {
        params: {
          subject: values.subject,
          latitude: area.latitude,
          longitude: area.longitude,
          radiusKm: 2
        }
      });
      setNearby(data);
      setMessage(data.length
        ? `Tutors within 2 km of ${area.label}`
        : `No tutors found within 2 km of ${area.label}`);
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Search failed');
    }
  }

  async function loadMyBookings() {
    if (role !== 'PARENT') return;
    try {
      const { data } = await api.get('/bookings/my');
      setMyBookings(Array.isArray(data) ? data : []);
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Unable to load booking history');
    }
  }

  function formatBookingTime(value: string) {
    if (!value) return '-';
    return new Date(value).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }

    useEffect(() => {
    if (location.pathname === '/dashboard' && !localStorage.getItem('instantTutorToken')) {
      navigate('/login');
      return;
    }
    if (location.pathname === '/dashboard' && role === 'PARENT') {
      loadMyBookings();
    }
    }, [location.pathname, role, navigate]);

  async function submitBooking(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const payload = bookingPayload(event.currentTarget, bookingArea);
    if (!bookingArea.latitude || !bookingArea.longitude) {
      await resolveBookingArea(event.currentTarget);
      setMessage('Location resolved. Check availability before booking again.');
      return;
    }
    if (!slotAvailability.available) {
      setMessage(slotAvailability.message || 'This time slot is unavailable');
      return;
    }

    try {
      const { data } = await api.post('/bookings', payload);
      setBooking(data);
      setMessage('Booking submitted');
      event.currentTarget.reset();
      setBookingArea({ latitude: 0, longitude: 0, label: '' });
      setSlotAvailability({ available: false, checking: false, message: '' });
      await loadMyBookings();
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Booking failed');
    }
  }

  async function tutorProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    const area = await geocodeArea(String(values.area || ''));
    if (!area) return;

    try {
      await api.post('/tutor/profile', {
        subject: values.subject,
        hourlyRate: Number(values.hourlyRate),
        latitude: area.latitude,
        longitude: area.longitude,
        radiusKm: Number(values.radiusKm || 2)
      });
      setMessage(`Tutor profile saved for ${area.label}`);
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Profile save failed');
    }
  }

  async function addAvailability(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(event.currentTarget));
    try {
      await api.post('/tutor/availability', {
        startTime: new Date(String(values.startTime)).toISOString(),
        endTime: new Date(String(values.endTime)).toISOString()
      });
      setMessage('Availability added');
    } catch (error: any) {
      setMessage(error.response?.data?.error || 'Availability failed');
    }
  }

    if (location.pathname === '/register') return <main className="auth-page">
    <section className="auth-promo">
      <span className="auth-badge">Join Instant Tutor</span>
      <h1>Learning becomes easier with the right guidance.</h1>
      <p>Create an account to find qualified tutors nearby or share your expertise with local families.</p>
      <ul>
        <li>Verified local tutor profiles</li>
        <li>Flexible hourly booking</li>
        <li>Simple rescheduling and cancellation</li>
      </ul>
    </section>
    <section className="auth-card-wrap">
      <div className="auth-card"><h2>Create account</h2><p className="auth-subtitle">Choose your role and get started.</p>
        <form onSubmit={event => auth(event, 'register')}>
          <label>Full name<input name="name" placeholder="Enter your full name" required /></label>
          <label>Email address<input name="email" type="email" placeholder="name@example.com" required /></label>
          <label>Password<input name="password" type="password" minLength={8} maxLength={72} placeholder="Minimum 8 characters" required /></label>
          <label>I am a<select name="role"><option value="PARENT">Parent</option><option value="TUTOR">Tutor</option></select></label>
          <button>Create account</button>
          <p className="auth-message">{message}</p>
          <p className="auth-switch">Already have an account? <a href="/login">Sign in</a></p>
        </form>
      </div>
    </section>
    </main>;

    if (location.pathname === '/login') return <main className="auth-page">
    <section className="auth-promo auth-promo-login">
      <span className="auth-badge">Welcome back</span>
      <h1>Continue where you left off.</h1>
      <p>Sign in to manage your tutor search, availability, bookings, and upcoming sessions.</p>
    </section>
    <section className="auth-card-wrap">
      <div className="auth-card"><h2>Sign in</h2><p className="auth-subtitle">Enter your account details.</p>
        <form onSubmit={event => auth(event, 'login')}>
          <label>Email address<input name="email" type="email" placeholder="name@example.com" required /></label>
          <label>Password<input name="password" type="password" placeholder="Enter your password" required /></label>
          <button>Sign in</button>
          <p className="auth-message">{message}</p>
          <p className="auth-switch">New to Instant Tutor? <a href="/register">Create account</a></p>
        </form>
      </div>
    </section>
    </main>;

    if (location.pathname === '/dashboard') return <main className="dashboard">
    <header className="dashboard-header">
      <span className="dashboard-role">{role === 'TUTOR' ? 'Tutor workspace' : 'Parent workspace'}</span>
      <h1>
        {role === 'TUTOR' && <>Tutor dashboard{localStorage.getItem('instantTutorName') && <>: <span className="dashboard-name">{localStorage.getItem('instantTutorName')}</span></>}</>}
        {role === 'PARENT' && <>Parent dashboard{localStorage.getItem('instantTutorName') && <>: <span className="dashboard-name">{localStorage.getItem('instantTutorName')}</span></>}</>}
      </h1>
      <p className="dashboard-subtitle">
        {role === 'TUTOR'
          ? 'Manage your profile, update availability, and stay ready for new booking requests.'
          : 'Find nearby tutors, request sessions, and track all bookings from one place.'}
      </p>
    </header>
    <p className="message">{message}</p>

    {role === 'PARENT' && <>
      <section className="panel"><h2>Find nearby tutors</h2>
        <form onSubmit={searchTutors}>
          <input name="subject" placeholder="Subject" required />
          <input name="area" placeholder="Enter neighborhood, area, or postal area" required />
          <button>Search within 2 km</button>
        </form>
        {nearby.map(tutor => <article className="tutor" key={tutor.id}><strong>{tutor.subject}</strong><span>${tutor.hourlyRate}/hour</span><span>{tutor.rating} rating</span></article>)}
      </section>

      <section className="panel"><h2>Book an hourly session</h2>
        <form onSubmit={submitBooking}>
          <input name="childName" placeholder="Child name" required />
          <input name="subject" placeholder="Subject" required
                 onChange={event => checkBookingAvailability(event.currentTarget.form!)} />
          <input name="area" placeholder="Enter neighborhood or area" required
                 onBlur={event => resolveBookingArea(event.currentTarget.form!)} />
          <div className="booking-time-row">
            <label>Start<input name="startTime" type="datetime-local" required
                   onChange={event => checkBookingAvailability(event.currentTarget.form!)} /></label>
            <label>End<input name="endTime" type="datetime-local" required
                   onChange={event => checkBookingAvailability(event.currentTarget.form!)} /></label>
          </div>
          <button type="submit" disabled={slotAvailability.checking || !slotAvailability.available}>
            {slotAvailability.checking ? 'Checking...' : slotAvailability.available ? 'Request booking' : 'Time unavailable'}
          </button>
        </form>
        {slotAvailability.message && <p className={slotAvailability.available ? 'success-message' : 'error-message'}>{slotAvailability.message}</p>}
        {booking && <p>Status: <strong>{booking.status}</strong>{booking.amount && ` — $${booking.amount}`}</p>}
      </section>

      <section className="panel"><h2>Booking history</h2>
        {myBookings.length === 0
          ? <p>No bookings yet.</p>
          : <table className="booking-history">
              <thead>
                <tr>
                  <th>Child</th>
                  <th>Subject</th>
                  <th>Start</th>
                  <th>End</th>
                  <th>Status</th>
                  <th>Amount</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {myBookings.map(b => (
                  <Fragment key={b.id}>
                    <tr>
                      <td>{b.childName}</td>
                      <td>{b.subject}</td>
                      <td>{formatBookingTime(b.startTime)}</td>
                      <td>{formatBookingTime(b.endTime)}</td>
                      <td>{b.status}</td>
                      <td>{b.amount ? `$${b.amount}` : '-'}</td>
                      <td>
                        {b.status !== 'CANCELLED' && b.status !== 'COMPLETED' && b.status !== 'EXPIRED' ? (
                          <div className="booking-actions">
                            <button type="button" onClick={() => beginReschedule(b)}>Reschedule</button>
                            <button type="button" className="cancel-button" onClick={() => cancelBooking(b.id)}>Cancel</button>
                          </div>
                        ) : '-'}
                      </td>
                    </tr>
                    {reschedulingId === b.id && (
                      <tr className="reschedule-row">
                        <td colSpan={7}>
                          <div className="reschedule-editor">
                            <label>New start<input type="datetime-local" value={rescheduleStart}
                              onChange={event => setRescheduleStart(event.target.value)} /></label>
                            <label>New end<input type="datetime-local" value={rescheduleEnd}
                              onChange={event => setRescheduleEnd(event.target.value)} /></label>
                            <button type="button" onClick={() => submitReschedule(b.id)}>Save</button>
                            <button type="button" className="cancel-button"
                              onClick={() => setReschedulingId(null)}>Close</button>
                          </div>
                        </td>
                      </tr>
                    )}
                  </Fragment>
                ))}
              </tbody>
            </table>
        }
      </section>
    </>}

    {role === 'TUTOR' && <>
      <section className="panel"><h2>Tutor profile</h2>
        <form onSubmit={tutorProfile}>
          <input name="subject" placeholder="Subject" required />
          <input name="hourlyRate" type="number" min="1" step="0.01" placeholder="Hourly rate" required />
          <input name="area" placeholder="Enter area or neighborhood" required />
          <input name="radiusKm" type="number" min="1" max="500" defaultValue="2" required />
          <button>Save profile</button>
        </form>
      </section>
      <section className="panel"><h2>Add availability</h2>
        <form onSubmit={addAvailability}>
          <label>Start<input name="startTime" type="datetime-local" required /></label>
          <label>End<input name="endTime" type="datetime-local" required /></label>
          <button>Add availability</button>
        </form>
      </section>
    </>}
  </main>;

  return <main className="landing">
    <section className="hero-section">
      <div className="hero-content">
        <span className="hero-badge">Trusted hourly learning</span>
        <h1>Find the right tutor, <span>right when you need one.</span></h1>
        <p>Match with qualified tutors near you based on subject, availability, and your preferred area.</p>
        <div className="hero-actions">
          <a className="button" href="/register">Find a tutor</a>
          <a className="button button-secondary" href="/register">Become a tutor</a>
        </div>
        <div className="hero-trust">
          <strong>4.9</strong>
          <span>★ ★ ★ ★ ★</span>
          <small>Rated by local parents</small>
        </div>
      </div>
    </section>

    <section className="landing-search">
      <h2>Start your tutoring search</h2>
      <div className="landing-search-grid">
        <label>Subject<input placeholder="Mathematics, Chemistry..." /></label>
        <label>Area<input placeholder="Neighborhood or postal area" /></label>
        <a className="button" href="/register">Search tutors</a>
      </div>
    </section>

    <section className="landing-features">
      <article><strong>1</strong><div><h3>Choose a subject</h3><p>Find an experienced tutor for the exact topic you need.</p></div></article>
      <article><strong>2</strong><div><h3>Check nearby availability</h3><p>Match tutors within your preferred local area.</p></div></article>
      <article><strong>3</strong><div><h3>Book by the hour</h3><p>Schedule convenient sessions and manage every booking.</p></div></article>
    </section>

    <footer className="landing-footer">
      <p>© 2026 Instant Tutor. All rights reserved.</p>
    </footer>
  </main>;
}
