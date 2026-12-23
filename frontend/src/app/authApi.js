export async function authPost(url, data) {

  const csrfResponse = await fetch('/api/auth/csrf', {
    credentials: 'same-origin',
    cache: 'no-store'
  });

  if (!csrfResponse.ok) {
    throw new Error('Unable to obtain security token');
  }

  const { headerName, token } = await csrfResponse.json();

  return fetch(url, {
    method: 'POST',
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/json',
      [headerName]: token
    },
    body: JSON.stringify(data)
  });
}