#include <poll.h>
#include <stdio.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <unistd.h>
static int query(int fd, const char *cmd, int status) {
  char reply[8192];
  struct pollfd p = {fd, POLLIN, 0};
  if (send(fd, cmd, strlen(cmd), 0) < 0 || poll(&p, 1, 2500) <= 0)
    return -1;
  int n = recv(fd, reply, sizeof(reply) - 1, 0);
  if (n <= 0)
    return -1;
  reply[n] = 0;
  if (status == 2) {
    if (n < 6 || strncmp(reply, "Band ", 5) || reply[5] < '0' ||
        reply[5] > '2' || (n > 6 && reply[6] != '\n' && reply[6] != '\r'))
      return -1;
    printf("band=%c\n", reply[5]);
    return reply[5] - '0';
  }
  if (!status)
    return strcmp(reply, "OK\n") && strcmp(reply, "OK");
  char *save;
  for (char *s = strtok_r(reply, "\n", &save); s;
       s = strtok_r(NULL, "\n", &save))
    if (!strncmp(s, "ssid=", 5) || !strncmp(s, "freq=", 5) ||
        !strncmp(s, "wpa_state=", 10))
      puts(s);
  return 0;
}
int main(int argc, char **argv) {
  int fd = socket(AF_UNIX, SOCK_DGRAM, 0);
  struct sockaddr_un addr = {.sun_family = AF_UNIX};
  if (fd < 0 || bind(fd, (void *)&addr, sizeof(sa_family_t)))
    return 2;
  strcpy(addr.sun_path, "/data/vendor/wifi/wpa/sockets/wlan0");
  if (connect(fd, (void *)&addr, sizeof(addr)))
    return 3;
  if (argc == 1) {
    int status = query(fd, "STATUS", 1);
    int band = query(fd, "DRIVER GETBAND", 2);
    return status && band < 0;
  }
  if (argc != 2 || strlen(argv[1]) != 1 || !strchr("012", *argv[1]))
    return 4;
  char cmd[] = "DRIVER SETBAND 0";
  cmd[sizeof(cmd) - 2] = *argv[1];
  if (query(fd, cmd, 0))
    return 5;
  if (query(fd, "DRIVER GETBAND", 2) != *argv[1] - '0')
    return 7;
  return query(fd, "REASSOCIATE", 0) ? 6 : 0;
}
