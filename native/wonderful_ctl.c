/*
 * Freestanding static ARM64 helper for Wonderful Kernel's root-only prctl
 * supercall (0x574E4446). Compiled with -nostdlib -static so it has zero libc
 * or dynamic linker dependencies and works across Android 10–17 (4KB & 16KB pages).
 *
 * Build:
 *   aarch64-linux-gcc -nostdlib -static -Os -ffreestanding -fno-stack-protector \
 *     -Wl,-z,max-page-size=16384 -Wl,--build-id=none \
 *     -o app/src/main/jniLibs/arm64-v8a/libwonderful_ctl.so native/wonderful_ctl.c
 */

#define SYS_write	64
#define SYS_exit_group	94
#define SYS_prctl	167

#define WONDERFUL_PRCTL_MAGIC	0x574E4446UL
#define WONDERFUL_PING_REPLY	0x574E4401L

#define WONDERFUL_CMD_PING		0UL
#define WONDERFUL_CMD_BUILD_INFO	1UL
#define WONDERFUL_CMD_VOLT_LIST		2UL
#define WONDERFUL_CMD_VOLT_GET_ALL	3UL
#define WONDERFUL_CMD_VOLT_SET		4UL
#define WONDERFUL_CMD_FV_TABLE		5UL

static char g_buf[16384];

static inline long sc5(long nr, long a0, long a1, long a2, long a3, long a4)
{
	register long x8 __asm__("x8") = nr;
	register long x0 __asm__("x0") = a0;
	register long x1 __asm__("x1") = a1;
	register long x2 __asm__("x2") = a2;
	register long x3 __asm__("x3") = a3;
	register long x4 __asm__("x4") = a4;

	__asm__ volatile("svc #0"
			 : "+r"(x0)
			 : "r"(x8), "r"(x1), "r"(x2), "r"(x3), "r"(x4)
			 : "memory");
	return x0;
}

static void write_all(int fd, const char *p, long len)
{
	while (len > 0) {
		long r = sc5(SYS_write, fd, (long)p, len, 0, 0);
		if (r <= 0)
			break;
		p += r;
		len -= r;
	}
}

static int str_eq(const char *a, const char *b)
{
	while (*a && *b) {
		if (*a != *b)
			return 0;
		a++;
		b++;
	}
	return *a == *b;
}

static int parse_int(const char *s, int *out)
{
	int neg = 0;
	long v = 0;

	if (!s || !*s)
		return 0;
	if (*s == '-') {
		neg = 1;
		s++;
	} else if (*s == '+') {
		s++;
	}
	if (*s < '0' || *s > '9')
		return 0;
	while (*s >= '0' && *s <= '9') {
		v = v * 10 + (*s - '0');
		if (v > 2000000L)
			return 0;
		s++;
	}
	if (*s != '\0')
		return 0;
	*out = neg ? (int)(-v) : (int)v;
	return 1;
}

static void write_int_ln(int v)
{
	char tmp[24];
	int pos = 0;
	unsigned int u;

	if (v < 0) {
		tmp[pos++] = '-';
		u = (unsigned int)(-(long)v);
	} else {
		u = (unsigned int)v;
	}
	char rev[16];
	int rlen = 0;
	do {
		rev[rlen++] = (char)('0' + (u % 10));
		u /= 10;
	} while (u > 0);
	while (rlen > 0)
		tmp[pos++] = rev[--rlen];
	tmp[pos++] = '\n';
	write_all(1, tmp, pos);
}

int ctl_main(long argc, char **argv)
{
	long r;

	if (argc < 2)
		return 2;

	if (str_eq(argv[1], "ping")) {
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_PING, 0, 0, 0);
		if (r == WONDERFUL_PING_REPLY) {
			write_all(1, "ok\n", 3);
			return 0;
		}
		return 1;
	}

	if (str_eq(argv[1], "build-info")) {
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_BUILD_INFO,
			(long)g_buf, (long)sizeof(g_buf), 0);
		if (r > 0) {
			write_all(1, g_buf, r);
			return 0;
		}
		return 1;
	}

	if (str_eq(argv[1], "volt-list")) {
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_VOLT_LIST,
			(long)g_buf, (long)sizeof(g_buf), 0);
		if (r > 0) {
			write_all(1, g_buf, r);
			return 0;
		}
		return 1;
	}

	if (str_eq(argv[1], "volt-get-all")) {
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_VOLT_GET_ALL,
			(long)g_buf, (long)sizeof(g_buf), 0);
		if (r > 0) {
			write_all(1, g_buf, r);
			return 0;
		}
		return 1;
	}

	if (str_eq(argv[1], "volt-set") && argc >= 4) {
		int uv = 0;
		int actual = 0;
		if (!parse_int(argv[3], &uv))
			return 2;
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_VOLT_SET,
			(long)argv[2], (long)uv, (long)&actual);
		if (r == 0) {
			write_int_ln(actual);
			return 0;
		}
		return 1;
	}

	if (str_eq(argv[1], "fv-table") && argc >= 3) {
		r = sc5(SYS_prctl, WONDERFUL_PRCTL_MAGIC, WONDERFUL_CMD_FV_TABLE,
			(long)argv[2], (long)g_buf, (long)sizeof(g_buf));
		if (r > 0) {
			write_all(1, g_buf, r);
			return 0;
		}
		return 1;
	}

	return 2;
}

__asm__(
	".global _start\n"
	"_start:\n"
	"  ldr x0, [sp]\n"
	"  add x1, sp, #8\n"
	"  bl ctl_main\n"
	"  mov x8, #94\n"
	"  svc #0\n"
);
