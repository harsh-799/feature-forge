const API_BASE_URL = import.meta.env.API_BASE_URL || 'http://localhost:8080';

const listeners = new Set();
const csrfListeners = new Set();

export const subscribeTo401 = (listener) => {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
};

const notify401 = () => {
  listeners.forEach((listener) => listener());
};

export const subscribeToCsrfToken = (listener) => {
  csrfListeners.add(listener);
  return () => {
    csrfListeners.delete(listener);
  };
};

const notifyCsrfToken = (token) => {
  csrfListeners.forEach((listener) => listener(token));
};

// In-memory CSRF token storage (strictly memory-only; never saved to localStorage or sessionStorage)
let inMemoryCsrfToken = null;
let csrfInitPromise = null;
let refreshAuthPromise = null;

export const setInMemoryCsrfToken = (token) => {
  inMemoryCsrfToken = token;
  notifyCsrfToken(token);
};

export const getInMemoryCsrfToken = () => inMemoryCsrfToken;

export const getCsrfInitPromise = () => csrfInitPromise;

export const clearInMemoryCsrfToken = () => {
  inMemoryCsrfToken = null;
  csrfInitPromise = null;
  notifyCsrfToken(null);
};

/**
 * Refresh access and refresh token cookies via POST /auth/refresh.
 * Uses a singleton promise so concurrent 401 responses share one rotation request.
 */
export const refreshAccessToken = async () => {
  if (refreshAuthPromise) {
    return refreshAuthPromise;
  }

  refreshAuthPromise = (async () => {
    const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
      },
    });

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}));
      throw { response: { data: errorData, status: response.status } };
    }

    const data = await response.json().catch(() => ({ success: true }));
    const rotatedCsrfToken = data?.csrfToken || data?.token || null;
    if (rotatedCsrfToken) {
      setInMemoryCsrfToken(rotatedCsrfToken);
    }
    return data;
  })().finally(() => {
    refreshAuthPromise = null;
  });

  return refreshAuthPromise;
};

const requestCsrfEndpoint = async () => {
  // Backend AuthController has @GetMapping("/csrf") under @RequestMapping("/auth") -> /auth/csrf
  let response = await fetch(`${API_BASE_URL}/auth/csrf`, {
    method: 'GET',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
    },
  });

  // Forward/backward compatibility fallback in case endpoint is mapped at /csrf
  if (response.status === 404) {
    response = await fetch(`${API_BASE_URL}/csrf`, {
      method: 'GET',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
      },
    });
  }

  return response;
};

/**
 * Fetch CSRF token from backend.
 * Uses a singleton promise to avoid duplicate /csrf requests during the same initialization cycle.
 * Backend sets HttpOnly cookie __Host-XSRF-TOKEN and returns JSON { csrfToken: string }.
 */
export const fetchCsrfToken = async () => {
  if (csrfInitPromise) {
    return csrfInitPromise;
  }

  csrfInitPromise = (async () => {
    try {
      let response = await requestCsrfEndpoint();

      if (response.status === 401) {
        const refreshData = await refreshAccessToken();
        const refreshedCsrfToken = refreshData?.csrfToken || refreshData?.token || inMemoryCsrfToken;
        if (refreshedCsrfToken) {
          setInMemoryCsrfToken(refreshedCsrfToken);
          return refreshedCsrfToken;
        }
        response = await requestCsrfEndpoint();
      }

      if (!response.ok) {
        const errorData = await response.json().catch(() => ({}));
        throw { response: { data: errorData, status: response.status } };
      }

      const data = await response.json();
      const token = data?.csrfToken || data?.token || null;
      setInMemoryCsrfToken(token);
      return token;
    } catch (err) {
      setInMemoryCsrfToken(null);
      throw err;
    } finally {
      csrfInitPromise = null;
    }
  })();

  return csrfInitPromise;
};

/**
 * State-changing methods require the CSRF token.
 * Safe methods (GET, HEAD, OPTIONS) do not require the CSRF token.
 */
const isStateChangingMethod = (method) => {
  const m = (method || 'GET').toUpperCase();
  return ['POST', 'PUT', 'PATCH', 'DELETE'].includes(m);
};

/**
 * Public endpoints where CSRF token is not required or not yet initialized
 */
const isCsrfExemptEndpoint = (url) => {
  const pathname = url.split('?')[0];
  return (
    pathname.endsWith('/auth/login') ||
    pathname.endsWith('/auth/register') ||
    pathname.endsWith('/auth/forgot-password') ||
    pathname.endsWith('/auth/reset-password') ||
    pathname.endsWith('/auth/refresh')
  );
};

const isAuthExcludedFrom401Refresh = (url) => {
  const pathname = url.split('?')[0];
  return (
    pathname.endsWith('/auth/login') ||
    pathname.endsWith('/auth/register') ||
    pathname.endsWith('/auth/forgot-password') ||
    pathname.endsWith('/auth/reset-password') ||
    pathname.endsWith('/auth/refresh') ||
    pathname.endsWith('/auth/csrf') ||
    pathname.endsWith('/csrf')
  );
};

export const request = async (path, options = {}) => {
  const url = path.startsWith('http') ? path : `${API_BASE_URL}${path}`;
  const method = (options.method || 'GET').toUpperCase();
  const isStateChanging = isStateChangingMethod(method);
  const isExempt = isCsrfExemptEndpoint(url);

  const headers = {
    'Content-Type': 'application/json',
    ...options.headers,
  };

  // Attach CSRF token strictly to state-changing requests (POST, PUT, PATCH, DELETE)
  if (isStateChanging) {
    if (!isExempt) {
      // Any POST, PUT, PATCH, or DELETE request must await this promise if CSRF initialization is still pending
      if (csrfInitPromise) {
        try {
          await csrfInitPromise;
        } catch {
          // Handled below if token remains unavailable
        }
      }

      // If token is missing and no promise is pending, attempt initialization once
      if (!inMemoryCsrfToken) {
        try {
          await fetchCsrfToken();
        } catch (err) {
          if (err?.response?.status === 401) {
            notify401();
            throw err;
          }
          // Handled below if token remains unavailable
        }
      }

      // Do not silently send an unsafe state-changing request without the CSRF token
      if (!inMemoryCsrfToken) {
        throw new Error('CSRF token is unavailable. State-changing request aborted for security.');
      }

      headers['X-XSRF-TOKEN'] = inMemoryCsrfToken;
    } else if (inMemoryCsrfToken) {
      // For exempt endpoints, attach token if already present in memory
      headers['X-XSRF-TOKEN'] = inMemoryCsrfToken;
    }
  }

  // All requests automatically include credentials (cookies)
  const fetchOptions = {
    ...options,
    credentials: options.credentials || 'include',
    headers,
  };

  const response = await fetch(url, fetchOptions);

  // Handle 401 Unauthorized: attempt one silent refresh-token rotation before logging out
  if (response.status === 401 && !isAuthExcludedFrom401Refresh(url)) {
    if (!options._retriedAuth) {
      try {
        await refreshAccessToken();
        return request(path, { ...options, _retriedAuth: true });
      } catch {
        // Refresh failed or refresh token missing/expired; fall through to global 401 logout
      }
    }

    notify401();
    const errorData = await response.json().catch(() => ({}));
    throw { response: { data: errorData, status: 401 } };
  }

  // Handle 403 Forbidden due to CSRF validation failure (e.g. CSRF token expired)
  // Note: Do not automatically retry every 403 response because 403 can also indicate authorization restrictions
  if (response.status === 403 && isStateChanging && !options._retriedCsrf) {
    const errorData = await response.clone().json().catch(() => ({}));
    const rawErrorText = typeof errorData === 'string' ? errorData : JSON.stringify(errorData).toLowerCase();
    const isCsrfFailure = rawErrorText.includes('csrf');

    if (isCsrfFailure) {
      try {
        await fetchCsrfToken();
        return request(path, { ...options, _retriedCsrf: true });
      } catch {
        // Fall through to regular error handling if re-fetch fails
      }
    }
  }

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw { response: { data: errorData, status: response.status } };
  }

  if (response.status === 204) {
    return null;
  }

  return response.json();
};
