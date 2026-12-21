import { createBrowserRouter } from 'react-router'
import { ProtectedRoute } from '@/auth/ProtectedRoute'
import { AppLayout } from '@/components/layout/AppLayout'
import BookingsPage from '@/pages/BookingsPage'
import DiscoveryPage from '@/pages/DiscoveryPage'
import HomePage from '@/pages/HomePage'
import EventCreatePage from '@/pages/EventCreatePage'
import EventAnalyticsPage from '@/pages/EventAnalyticsPage'
import EventDetailPage from '@/pages/EventDetailPage'
import EventEditPage from '@/pages/EventEditPage'
import LoginPage from '@/pages/LoginPage'
import NotAllowedPage from '@/pages/NotAllowedPage'
import NotificationsPage from '@/pages/NotificationsPage'
import NotFoundPage from '@/pages/NotFoundPage'
import OrganizerDashboardPage from '@/pages/OrganizerDashboardPage'
import OrganizerEventsPage from '@/pages/OrganizerEventsPage'
import SignupPage from '@/pages/SignupPage'
import TicketPage from '@/pages/TicketPage'
import CheckoutPage from '@/pages/CheckoutPage'

export const router = createBrowserRouter([
  {
    element: <AppLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'events', element: <DiscoveryPage /> },
      { path: 'events/:id', element: <EventDetailPage /> },
      { path: 'login', element: <LoginPage /> },
      { path: 'signup', element: <SignupPage /> },
      { path: 'not-allowed', element: <NotAllowedPage /> },
      {
        element: <ProtectedRoute role="ORGANIZER" />,
        children: [
          { path: 'organizer/dashboard', element: <OrganizerDashboardPage /> },
          { path: 'organizer/events', element: <OrganizerEventsPage /> },
          { path: 'organizer/events/new', element: <EventCreatePage /> },
          { path: 'organizer/events/:id/edit', element: <EventEditPage /> },
          { path: 'organizer/events/:id/analytics', element: <EventAnalyticsPage /> },
        ],
      },
      {
        element: <ProtectedRoute role="ATTENDEE" />,
        children: [
          { path: 'checkout/:reservationId', element: <CheckoutPage /> },
          { path: 'bookings', element: <BookingsPage /> },
          { path: 'tickets/:bookingId', element: <TicketPage /> },
        ],
      },
      {
        element: <ProtectedRoute />,
        children: [{ path: 'notifications', element: <NotificationsPage /> }],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
