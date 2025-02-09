import socket

clientsocket = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
clientsocket.connect(('localhost', 12345))

while True:
    message = input("message: ") + '\n'
    clientsocket.send(message.encode('utf-8'))
    lines = clientsocket.recv(1024)
    lines=lines.decode("utf-8")
    print(lines)
