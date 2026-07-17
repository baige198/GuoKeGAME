import { request } from '../utils/http';

export function fetchGameDetail(gameId) {
  return request({
    url: `/app/content/${gameId}/detail/`,
    method: 'GET',
    auth: true
  });
}

export function recordGameTransfer(gameId) {
  return request({
    url: `/app/content/${gameId}/transfer/`,
    method: 'POST',
    data: {},
    auth: false
  });
}

export function toggleAppFavorite(gameId) {
  return request({
    url: `/app/content/${gameId}/favorite/`,
    method: 'POST',
    data: {},
    auth: true
  });
}
